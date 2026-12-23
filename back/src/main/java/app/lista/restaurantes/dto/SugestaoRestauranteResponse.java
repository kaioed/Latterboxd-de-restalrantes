package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.TipoComida;

/**
 * Uma sugestão da busca por nome (o "autocompletar"). Só o que a lista de opções precisa.
 *
 * @param distanciaKm distância até o usuário, em km; null se ele não mandou onde está
 */
public record SugestaoRestauranteResponse(
        Long id,
        String nome,
        String endereco,
        TipoComida tipoComida,
        Double distanciaKm
) {
}
