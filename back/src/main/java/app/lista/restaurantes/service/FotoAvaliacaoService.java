package app.lista.restaurantes.service;

import app.lista.restaurantes.entity.FotoAvaliacao;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.FotoAvaliacaoRef;
import app.lista.restaurantes.repository.FotoAvaliacaoRepository;
import app.lista.restaurantes.repository.ListaItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Fotos que a pessoa tirou no restaurante, presas à avaliação ("Já fui") dela.
 * Como na foto de perfil (FotoService), a imagem nunca é guardada do jeito que chegou:
 * é lida, reduzida para no máximo 1600 px no lado maior e regravada como JPEG, sem metadados.
 */
@Service
@RequiredArgsConstructor
public class FotoAvaliacaoService {

    public static final int MAXIMO_POR_AVALIACAO = 4;
    /** Lado maior da foto gravada, em pixels: nítida na tela cheia e ainda leve. */
    static final int MAIOR_LADO = 1600;

    private final FotoAvaliacaoRepository fotos;
    private final ListaItemRepository lista;

    /** Endereço público de uma foto. O id nunca muda de imagem, então pode ficar em cache. */
    public static String url(Long fotoId) {
        return "/avaliacoes/fotos/" + fotoId;
    }

    /** Envia fotos para um item da minha lista. Devolve os endereços de todas as fotos do item. */
    @Transactional
    public List<String> adicionar(Long usuarioId, Long itemId, List<MultipartFile> arquivos) {
        ListaItem item = lista.findByIdAndUsuarioId(itemId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item " + itemId + " não encontrado na sua lista"));
        if (item.getStatus() != StatusLista.JA_FUI) {
            throw new RegraNegocioException("Só dá para pôr fotos em restaurantes marcados como \"Já fui\"");
        }
        List<MultipartFile> validos = arquivos == null ? List.of()
                : arquivos.stream().filter(a -> a != null && !a.isEmpty()).toList();
        if (validos.isEmpty()) {
            throw new RegraNegocioException("Escolha pelo menos uma foto");
        }
        long jaTem = fotos.countByListaItemId(itemId);
        if (jaTem + validos.size() > MAXIMO_POR_AVALIACAO) {
            throw new RegraNegocioException("Cada avaliação pode ter no máximo " + MAXIMO_POR_AVALIACAO + " fotos"
                    + (jaTem > 0 ? " (esta já tem " + jaTem + ")" : ""));
        }
        // Trata todas antes de gravar: se uma não for imagem, nenhuma é salva
        List<byte[]> tratadas = validos.stream().map(FotoAvaliacaoService::tratar).toList();
        tratadas.forEach(jpeg -> fotos.save(new FotoAvaliacao(item, jpeg)));
        return urls(List.of(itemId)).getOrDefault(itemId, List.of());
    }

    @Transactional
    public void remover(Long usuarioId, Long itemId, Long fotoId) {
        fotos.delete(fotos.buscarDoUsuario(usuarioId, itemId, fotoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto " + fotoId + " não encontrada")));
    }

    /** Ao virar "Quero ir", a avaliação deixa de existir, e as fotos vão junto. */
    @Transactional
    public void removerTodas(Long itemId) {
        fotos.apagarDoItem(itemId);
    }

    @Transactional(readOnly = true)
    public byte[] imagem(Long fotoId) {
        return fotos.buscarImagem(fotoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto " + fotoId + " não encontrada"));
    }

    /** Os endereços das fotos de cada item (itens sem foto ficam fora do mapa). Um SELECT só. */
    @Transactional(readOnly = true)
    public Map<Long, List<String>> urls(Collection<Long> itemIds) {
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        return fotos.buscarRefs(itemIds).stream().collect(Collectors.groupingBy(
                FotoAvaliacaoRef::itemId,
                Collectors.mapping(r -> url(r.id()), Collectors.toList())));
    }

    private static byte[] tratar(MultipartFile arquivo) {
        try (InputStream entrada = arquivo.getInputStream()) {
            return FotoService.paraJpeg(FotoService.reduzirProporcional(FotoService.ler(entrada), MAIOR_LADO));
        } catch (IOException e) {
            throw new RegraNegocioException("Não foi possível ler a imagem");
        }
    }
}
