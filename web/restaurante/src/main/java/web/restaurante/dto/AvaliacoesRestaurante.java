package web.restaurante.dto;

import java.util.List;

/**
 * O que as pessoas acharam de um restaurante: o resumo das notas, as avaliações de quem eu sigo
 * e as das outras pessoas, em páginas (as minhas ficam de fora: a página já mostra a minha).
 */
public record AvaliacoesRestaurante(ResumoNotas resumo, List<FeedItemResponse> amigos,
                                    PaginaResponse<FeedItemResponse> outras) {

    public AvaliacoesRestaurante {
        amigos = amigos == null ? List.of() : amigos;
    }
}
