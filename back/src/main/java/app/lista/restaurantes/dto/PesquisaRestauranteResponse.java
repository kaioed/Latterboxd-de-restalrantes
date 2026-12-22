package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.TipoComida;

import java.util.List;

/**
 * Resultado da pesquisa que o admin faz antes de cadastrar: tudo o que conseguimos descobrir
 * a partir do nome e do endereço. Vai para o formulário já preenchido, para ele conferir.
 *
 * @param encontrouEstabelecimento true: achamos o próprio estabelecimento no OpenStreetMap;
 *                                 false: só achamos o endereço (tipo e Instagram foram chutados ou ficaram vazios)
 * @param nomeNoMapa     nome do estabelecimento como está no OSM (pode diferir do digitado)
 * @param osmId          "node/123", para não importar o mesmo lugar de novo depois
 * @param jaCadastradoId se o restaurante já existe no app, o id dele
 * @param avisos         frases para mostrar ao admin (o que achamos e o que conferir)
 */
public record PesquisaRestauranteResponse(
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
