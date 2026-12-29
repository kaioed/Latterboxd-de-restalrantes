package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.ListaItem;

import java.util.List;

/**
 * Uma avaliação com quem a fez (no feed, na página do restaurante e na página da própria avaliação).
 * interacao: curtidas e comentários.
 */
public record FeedItemResponse(UsuarioResumo usuario, ListaItemResponse avaliacao, InteracaoResponse interacao) {

    public static FeedItemResponse de(ListaItem i, List<String> fotos, InteracaoResponse interacao) {
        return new FeedItemResponse(UsuarioResumo.de(i.getUsuario()), ListaItemResponse.de(i, fotos),
                interacao == null ? InteracaoResponse.NENHUMA : interacao);
    }
}
