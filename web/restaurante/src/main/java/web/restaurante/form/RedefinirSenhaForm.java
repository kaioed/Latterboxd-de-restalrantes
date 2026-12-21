package web.restaurante.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Tela de nova senha. A confirmação só é conferida aqui no site; a API recebe a senha uma vez. */
@Data
public class RedefinirSenhaForm {

    @NotBlank(message = "Digite a nova senha")
    @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
    private String novaSenha;

    @NotBlank(message = "Repita a nova senha")
    private String confirmacao;
}
