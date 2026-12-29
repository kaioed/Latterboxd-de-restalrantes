package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.AvaliacoesRestauranteResponse;
import app.lista.restaurantes.dto.FeedItemResponse;
import app.lista.restaurantes.dto.InteracaoResponse;
import app.lista.restaurantes.dto.PaginaResponse;
import app.lista.restaurantes.dto.ResumoNotasResponse;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.RestauranteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Nota média e avaliações de um restaurante, para a página dele. */
@Service
@RequiredArgsConstructor
public class AvaliacoesRestauranteService {

    private static final int TAMANHO_MAXIMO = 50;
    /** Quem não está logado não tem id: -1 não é de ninguém, então ninguém é tirado da lista. */
    private static final long NINGUEM = -1L;

    private final ListaItemRepository lista;
    private final RestauranteRepository restaurantes;
    private final FotoAvaliacaoService fotoService;
    private final InteracaoService interacaoService;

    /** euId: quem está vendo (null sem login). */
    @Transactional(readOnly = true)
    public AvaliacoesRestauranteResponse buscar(Long restauranteId, Long euId, int pagina, int tamanho) {
        if (!restaurantes.existsById(restauranteId)) {
            throw new RecursoNaoEncontradoException("Restaurante " + restauranteId + " não encontrado");
        }
        int p = Math.max(pagina, 0);
        int t = Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO);
        long eu = euId == null ? NINGUEM : euId;

        // Os amigos aparecem só na primeira página (é uma lista curta, que fica no topo)
        List<ListaItem> amigos = euId != null && p == 0 ? lista.buscarDosAmigos(restauranteId, eu) : List.of();
        Slice<ListaItem> outras = lista.buscarDosOutros(restauranteId, eu, PageRequest.of(p, t));

        // As fotos, curtidas e comentários das duas listas de uma vez
        List<Long> ids = Stream.concat(amigos.stream(), outras.getContent().stream()).map(ListaItem::getId).toList();
        Map<Long, List<String>> fotos = fotoService.urls(ids);
        Map<Long, InteracaoResponse> interacoes = interacaoService.resumo(ids, euId);

        return new AvaliacoesRestauranteResponse(
                resumo(restauranteId),
                amigos.stream().map(i -> FeedItemResponse.de(i, fotos.get(i.getId()), interacoes.get(i.getId()))).toList(),
                new PaginaResponse<>(
                        outras.getContent().stream()
                                .map(i -> FeedItemResponse.de(i, fotos.get(i.getId()), interacoes.get(i.getId())))
                                .toList(),
                        p, t, outras.hasNext()));
    }

    private ResumoNotasResponse resumo(Long restauranteId) {
        long[] porNota = new long[5];
        for (Object[] linha : lista.contarNotas(restauranteId)) {
            int nota = ((Number) linha[0]).intValue();
            if (nota >= 1 && nota <= 5) {
                porNota[nota - 1] = ((Number) linha[1]).longValue();
            }
        }
        return calcular(porNota, lista.countByRestauranteIdAndStatus(restauranteId, StatusLista.QUERO_IR));
    }

    /** A conta da média, separada para dar para testar sem banco. */
    static ResumoNotasResponse calcular(long[] porNota, long queremIr) {
        long total = 0;
        long soma = 0;
        for (int i = 0; i < porNota.length; i++) {
            total += porNota[i];
            soma += porNota[i] * (i + 1);
        }
        // Uma casa decimal: 4.333... vira 4.3
        Double media = total == 0 ? null : Math.round(soma * 10.0 / total) / 10.0;
        List<Long> lista = new ArrayList<>(Arrays.stream(porNota).boxed().toList());
        return new ResumoNotasResponse(media, total, queremIr, lista);
    }
}
