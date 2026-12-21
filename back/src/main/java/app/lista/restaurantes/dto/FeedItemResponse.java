package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.ListaItem;

/** Uma entrada do feed: quem avaliou e a avaliação (com o restaurante dentro). */
public record FeedItemResponse(UsuarioResumo usuario, ListaItemResponse avaliacao) {

    public static FeedItemResponse de(ListaItem i) {
        return new FeedItemResponse(UsuarioResumo.de(i.getUsuario()), ListaItemResponse.de(i));
    }
}
