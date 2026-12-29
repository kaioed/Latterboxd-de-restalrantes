package app.lista.restaurantes.dto;

import java.util.List;

/**
 * O que a página de um restaurante mostra sobre o que as pessoas acharam.
 * amigos: avaliações de quem eu sigo (vazio sem login ou fora da primeira página).
 * outras: as avaliações das demais pessoas, em páginas (sem as minhas e as dos amigos).
 */
public record AvaliacoesRestauranteResponse(ResumoNotasResponse resumo,
                                            List<FeedItemResponse> amigos,
                                            PaginaResponse<FeedItemResponse> outras) {
}
