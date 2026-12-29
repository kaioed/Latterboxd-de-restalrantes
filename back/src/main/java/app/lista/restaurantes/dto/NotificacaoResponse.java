package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.Notificacao;
import app.lista.restaurantes.entity.TipoNotificacao;

import java.time.Instant;

/**
 * Uma notificação. avaliacaoId, restauranteId e restauranteNome vêm vazios em SEGUIU.
 * trecho: o começo do comentário (em COMENTOU e RESPONDEU).
 */
public record NotificacaoResponse(Long id, TipoNotificacao tipo, UsuarioResumo autor, Long avaliacaoId,
                                  Long restauranteId, String restauranteNome, String trecho,
                                  boolean lida, Instant criadaEm) {

    /** Comentários longos aparecem cortados na lista de notificações. */
    static final int TAMANHO_TRECHO = 120;

    public static NotificacaoResponse de(Notificacao n) {
        var item = n.getListaItem();
        var restaurante = item == null ? null : item.getRestaurante();
        String texto = n.getComentario() == null ? null : n.getComentario().getTexto();
        String trecho = texto == null || texto.length() <= TAMANHO_TRECHO
                ? texto : texto.substring(0, TAMANHO_TRECHO).strip() + "…";
        return new NotificacaoResponse(n.getId(), n.getTipo(), UsuarioResumo.de(n.getAutor()),
                item == null ? null : item.getId(),
                restaurante == null ? null : restaurante.getId(),
                restaurante == null ? null : restaurante.getNome(),
                trecho, n.isLida(), n.getCriadaEm());
    }
}
