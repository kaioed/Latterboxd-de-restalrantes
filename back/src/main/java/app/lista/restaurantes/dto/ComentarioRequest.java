package app.lista.restaurantes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ComentarioRequest(
        @NotBlank(message = "Escreva o comentário")
        @Size(max = 500, message = "O comentário pode ter no máximo 500 caracteres")
        String texto
) {
}
