package web.restaurante.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Enviado como JSON para POST /auth/login.
 * As anotações são conferidas pelo @Valid no controller: com erro, a API nem é chamada.
 */
@Data
public class LoginForm {

    @NotBlank(message = "Digite o e-mail")
    @Email(regexp = Regras.EMAIL, message = "E-mail inválido")
    private String email;

    @NotBlank(message = "Digite a senha")
    private String senha;
}
