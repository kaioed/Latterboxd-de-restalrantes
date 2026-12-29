package app.lista.restaurantes.dto;

import java.time.Instant;

/** Um comentário numa avaliação. podeApagar: quem está vendo pode apagar este comentário. */
public record ComentarioResponse(Long id, UsuarioResumo usuario, String texto, Instant criadoEm, boolean podeApagar) {
}
