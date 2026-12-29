package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.FeedItemResponse;
import app.lista.restaurantes.dto.InteracaoResponse;
import app.lista.restaurantes.dto.PaginaResponse;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.repository.ListaItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FeedService {

    private static final int TAMANHO_MAXIMO = 50;

    private final ListaItemRepository listaRepository;
    private final FotoAvaliacaoService fotoService;
    private final InteracaoService interacaoService;

    @Transactional(readOnly = true)
    public PaginaResponse<FeedItemResponse> feed(Long usuarioId, int pagina, int tamanho) {
        // Limites para ninguém pedir "tamanho=1000000" e pesar o servidor
        int p = Math.max(pagina, 0);
        int t = Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO);

        Slice<ListaItem> fatia = listaRepository.buscarFeed(usuarioId, PageRequest.of(p, t));
        List<Long> ids = fatia.getContent().stream().map(ListaItem::getId).toList();
        Map<Long, List<String>> fotos = fotoService.urls(ids);
        Map<Long, InteracaoResponse> interacoes = interacaoService.resumo(ids, usuarioId);
        return new PaginaResponse<>(
                fatia.getContent().stream()
                        .map(i -> FeedItemResponse.de(i, fotos.get(i.getId()), interacoes.get(i.getId())))
                        .toList(),
                p, t, fatia.hasNext());
    }
}
