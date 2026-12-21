package web.restaurante.client;

import lombok.Getter;

import java.util.Map;

/**
 * A API respondeu com erro (4xx/5xx). Guarda o status, a mensagem e os erros por campo
 * que vieram no JSON de erro, para mostrarmos no formulário.
 */
@Getter
public class ApiException extends RuntimeException {

    private final int status;
    private final Map<String, String> campos;

    public ApiException(int status, String mensagem, Map<String, String> campos) {
        super(mensagem);
        this.status = status;
        this.campos = campos == null ? Map.of() : campos;
    }

    /** 400 (dados inválidos) ou 409 (conflito): erro de quem preencheu, mostrado no formulário. */
    public boolean isErroDoFormulario() {
        return status == 400 || status == 409;
    }
}
