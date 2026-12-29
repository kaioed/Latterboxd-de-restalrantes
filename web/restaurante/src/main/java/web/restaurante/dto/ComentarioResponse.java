package web.restaurante.dto;

import java.time.Instant;

/** Um comentário numa avaliação. podeApagar: eu posso apagar (escrevi, a avaliação é minha ou sou admin). */
public record ComentarioResponse(Long id, UsuarioResumo usuario, String texto, Instant criadoEm, boolean podeApagar) {
}
