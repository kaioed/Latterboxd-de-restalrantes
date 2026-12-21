package app.lista.restaurantes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** token: o que veio no link do e-mail. */
public record RedefinirSenhaRequest(

        @NotBlank(message = "Link inválido")
        @Size(max = 100, message = "Link inválido")
        String token,

        // Mesma regra do cadastro (o BCrypt só considera os primeiros 72 bytes)
        @NotBlank(message = "A senha é obrigatória")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
        String novaSenha
) {
}
