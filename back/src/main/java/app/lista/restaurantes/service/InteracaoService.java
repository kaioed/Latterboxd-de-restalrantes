package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.ComentarioResponse;
import app.lista.restaurantes.dto.FeedItemResponse;
import app.lista.restaurantes.dto.InteracaoResponse;
import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.entity.Comentario;
import app.lista.restaurantes.entity.Curtida;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.AcessoNegadoException;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.ComentarioRepository;
import app.lista.restaurantes.repository.CurtidaRepository;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Curtidas e comentários nas avaliações ("Já fui"). Qualquer pessoa logada pode curtir e comentar.
 * Um comentário pode ser apagado por quem o escreveu, pelo dono da avaliação e pelo admin.
 */
@Service
@RequiredArgsConstructor
public class InteracaoService {

    private final ListaItemRepository lista;
    private final UsuarioRepository usuarios;
    private final CurtidaRepository curtidas;
    private final ComentarioRepository comentarios;
    private final FotoAvaliacaoService fotoService;
    private final NotificacaoService notificacaoService;

    /** Uma avaliação sozinha, com fotos, curtidas e comentários (a página da avaliação). */
    @Transactional(readOnly = true)
    public FeedItemResponse avaliacao(Long euId, Long itemId) {
        ListaItem item = buscarAvaliacao(itemId);
        return FeedItemResponse.de(item, fotoService.urls(List.of(itemId)).get(itemId),
                resumo(List.of(itemId), euId).get(itemId));
    }

    // ---------- Curtidas ----------

    @Transactional
    public InteracaoResponse curtir(Long euId, Long itemId) {
        ListaItem item = buscarAvaliacao(itemId);
        if (!curtidas.existsByUsuarioIdAndListaItemId(euId, itemId)) {
            try {
                Usuario eu = buscarUsuario(euId);
                curtidas.saveAndFlush(new Curtida(eu, item));
                notificacaoService.curtiu(eu, item);
            } catch (DataIntegrityViolationException e) {
                // Dois cliques ao mesmo tempo: o outro já gravou a curtida. Está curtido, então tudo certo.
            }
        }
        return resumoDe(itemId, euId);
    }

    @Transactional
    public InteracaoResponse descurtir(Long euId, Long itemId) {
        ListaItem item = buscarAvaliacao(itemId);
        if (curtidas.descurtir(euId, itemId) > 0) { // não ter curtido não é erro
            notificacaoService.descurtiu(euId, item);
        }
        return resumoDe(itemId, euId);
    }

    // ---------- Comentários ----------

    @Transactional(readOnly = true)
    public List<ComentarioResponse> comentarios(Long euId, boolean admin, Long itemId) {
        ListaItem item = buscarAvaliacao(itemId);
        return comentarios.findByListaItemIdOrderByIdAsc(itemId).stream()
                .map(c -> resposta(c, podeApagar(c, item, euId, admin)))
                .toList();
    }

    @Transactional
    public ComentarioResponse comentar(Long euId, Long itemId, String texto) {
        ListaItem item = buscarAvaliacao(itemId);
        String limpo = texto == null ? "" : texto.strip();
        if (limpo.isEmpty()) {
            throw new RegraNegocioException("Escreva o comentário");
        }
        if (limpo.length() > 500) {
            throw new RegraNegocioException("O comentário pode ter no máximo 500 caracteres");
        }
        Comentario salvo = comentarios.save(new Comentario(buscarUsuario(euId), item, limpo));
        notificacaoService.comentou(salvo);
        return resposta(salvo, true);
    }

    @Transactional
    public void apagarComentario(Long euId, boolean admin, Long itemId, Long comentarioId) {
        Comentario c = comentarios.findByIdAndListaItemId(comentarioId, itemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Comentário " + comentarioId + " não encontrado"));
        if (!podeApagar(c, c.getListaItem(), euId, admin)) {
            throw new AcessoNegadoException("Só quem escreveu, o dono da avaliação ou o admin apagam um comentário");
        }
        comentarios.delete(c);
    }

    // ---------- Resumo para listas (feed, página do restaurante) ----------

    /** Curtidas, "eu curti" e número de comentários de várias avaliações, em 3 SELECTs no total. */
    @Transactional(readOnly = true)
    public Map<Long, InteracaoResponse> resumo(Collection<Long> itemIds, Long euId) {
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> porCurtidas = contagem(curtidas.contar(itemIds));
        Map<Long, Long> porComentarios = contagem(comentarios.contar(itemIds));
        Set<Long> curti = euId == null ? Set.of() : curtidas.curtidasPor(euId, itemIds);
        Map<Long, InteracaoResponse> resultado = new HashMap<>();
        for (Long id : itemIds) {
            resultado.put(id, new InteracaoResponse(porCurtidas.getOrDefault(id, 0L), curti.contains(id),
                    porComentarios.getOrDefault(id, 0L)));
        }
        return resultado;
    }

    private InteracaoResponse resumoDe(Long itemId, Long euId) {
        return new InteracaoResponse(curtidas.countByListaItemId(itemId),
                curtidas.existsByUsuarioIdAndListaItemId(euId, itemId),
                comentarios.countByListaItemId(itemId));
    }

    private static Map<Long, Long> contagem(List<Object[]> linhas) {
        Map<Long, Long> mapa = new HashMap<>();
        for (Object[] linha : linhas) {
            mapa.put(((Number) linha[0]).longValue(), ((Number) linha[1]).longValue());
        }
        return mapa;
    }

    // ---------- Ajudantes ----------

    /** Só avaliações ("Já fui") recebem curtidas e comentários. "Quero ir" responde 404, como se não existisse. */
    private ListaItem buscarAvaliacao(Long itemId) {
        return lista.findComUsuarioById(itemId)
                .filter(i -> i.getStatus() == StatusLista.JA_FUI)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Avaliação " + itemId + " não encontrada"));
    }

    private Usuario buscarUsuario(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sua conta não existe mais. Entre de novo."));
    }

    static boolean podeApagar(Comentario c, ListaItem item, Long euId, boolean admin) {
        return admin || euId != null
                && (euId.equals(c.getUsuario().getId()) || euId.equals(item.getUsuario().getId()));
    }

    private static ComentarioResponse resposta(Comentario c, boolean podeApagar) {
        return new ComentarioResponse(c.getId(), UsuarioResumo.de(c.getUsuario()), c.getTexto(), c.getCriadoEm(),
                podeApagar);
    }
}
