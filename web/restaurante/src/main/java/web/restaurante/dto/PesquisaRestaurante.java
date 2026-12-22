package web.restaurante.dto;

import java.util.List;

/**
 * Resposta de GET /admin/restaurantes/pesquisa: o que a API descobriu no OpenStreetMap a partir
 * do nome e do endereço (coordenadas, tipo, Instagram...), mais avisos para o admin conferir.
 */
public record PesquisaRestaurante(
        boolean encontrouEstabelecimento,
        String nome,
        String endereco,
        Double latitude,
        Double longitude,
        TipoComida tipoComida,
        String instagram,
        String nomeNoMapa,
        String osmId,
        String osmUrl,
        Long jaCadastradoId,
        List<String> avisos
) {
}
