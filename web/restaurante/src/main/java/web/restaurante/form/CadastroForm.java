package web.restaurante.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Enviado como JSON para POST /auth/registro. Mesmas regras da API. */
@Data
public class CadastroForm {

    @NotBlank(message = "Digite seu nome")
    @Size(max = 80, message = "O nome pode ter no máximo 80 caracteres")
    private String nome;

    @NotBlank(message = "Digite o e-mail")
    @Email(regexp = Regras.EMAIL, message = "E-mail inválido")
    @Size(max = 254, message = "E-mail muito longo")
    private String email;

    @NotBlank(message = "Crie uma senha")
    @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
    private String senha;
}
