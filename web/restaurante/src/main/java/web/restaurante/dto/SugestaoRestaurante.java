package web.restaurante.dto;

/**
 * Uma sugestão da busca por nome (GET /restaurantes/sugestoes da API).
 *
 * @param distanciaKm distância até o usuário, em km; null se ele não informou onde está
 */
public record SugestaoRestaurante(Long id, String nome, String endereco, TipoComida tipoComida, Double distanciaKm) {
}
