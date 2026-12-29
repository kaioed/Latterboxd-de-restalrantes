package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.NotificacaoResponse;
import app.lista.restaurantes.dto.PaginaResponse;
import app.lista.restaurantes.entity.Comentario;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.Notificacao;
import app.lista.restaurantes.entity.TipoNotificacao;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.repository.NotificacaoRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria e lista as notificações. Os outros services chamam os métodos daqui dentro da própria
 * transação deles: se curtir der errado, a notificação também não fica gravada.
 * Ninguém é avisado sobre o que fez a si mesmo.
 */
@Service
@RequiredArgsConstructor
public class NotificacaoService {

    private static final int TAMANHO_MAXIMO = 50;

    private final NotificacaoRepository notificacoes;
    private final UsuarioRepository usuarios;

    // ---------- Criar (e desfazer) ----------

    @Transactional
    public void seguiu(Usuario autor, Usuario seguido) {
        criar(seguido, autor, TipoNotificacao.SEGUIU, null, null);
    }

    @Transactional
    public void deixouDeSeguir(Long autorId, Long seguidoId) {
        notificacoes.apagar(autorId, seguidoId, TipoNotificacao.SEGUIU, null);
    }

    @Transactional
    public void curtiu(Usuario autor, ListaItem item) {
        criar(item.getUsuario(), autor, TipoNotificacao.CURTIU, item, null);
    }

    @Transactional
    public void descurtiu(Long autorId, ListaItem item) {
        notificacoes.apagar(autorId, item.getUsuario().getId(), TipoNotificacao.CURTIU, item.getId());
    }

    /**
     * Avisa o dono da avaliação (COMENTOU) e quem já tinha comentado nela (RESPONDEU).
     * Chame antes de salvar o comentário novo, ou depois: quem comentou agora é tirado da lista de todo jeito.
     */
    @Transactional
    public void comentou(Comentario comentario) {
        ListaItem item = comentario.getListaItem();
        Usuario autor = comentario.getUsuario();
        Long donoId = item.getUsuario().getId();
        criar(item.getUsuario(), autor, TipoNotificacao.COMENTOU, item, comentario);
        for (Long outroId : notificacoes.quemComentou(item.getId())) {
            if (!outroId.equals(donoId) && !outroId.equals(autor.getId())) {
                // getReferenceById: só a referência (o id), sem ler a pessoa do banco
                criar(usuarios.getReferenceById(outroId), autor, TipoNotificacao.RESPONDEU, item, comentario);
            }
        }
    }

    private void criar(Usuario destinatario, Usuario autor, TipoNotificacao tipo, ListaItem item, Comentario comentario) {
        if (destinatario.getId().equals(autor.getId())) {
            return; // curtir ou comentar a própria avaliação não gera aviso
        }
        notificacoes.save(new Notificacao(destinatario, autor, tipo, item, comentario));
    }

    // ---------- Ler ----------

    @Transactional(readOnly = true)
    public PaginaResponse<NotificacaoResponse> listar(Long euId, int pagina, int tamanho) {
        int p = Math.max(pagina, 0);
        int t = Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO);
        Slice<Notificacao> fatia = notificacoes.findByDestinatarioIdOrderByCriadaEmDescIdDesc(euId, PageRequest.of(p, t));
        return new PaginaResponse<>(fatia.getContent().stream().map(NotificacaoResponse::de).toList(),
                p, t, fatia.hasNext());
    }

    @Transactional(readOnly = true)
    public long naoLidas(Long euId) {
        return notificacoes.countByDestinatarioIdAndLidaFalse(euId);
    }

    @Transactional
    public void marcarComoLidas(Long euId) {
        notificacoes.marcarTodasComoLidas(euId);
    }
}
