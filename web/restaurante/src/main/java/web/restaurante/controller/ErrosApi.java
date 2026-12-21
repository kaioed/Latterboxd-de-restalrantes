package web.restaurante.controller;

import org.springframework.beans.NotReadablePropertyException;
import org.springframework.validation.BindingResult;
import web.restaurante.client.ApiException;

/**
 * Quem valida os dados é a API. Aqui copiamos os erros que ela devolveu para o BindingResult
 * do formulário, e o Thymeleaf mostra cada um embaixo do seu campo (th:errors).
 */
final class ErrosApi {

    private ErrosApi() {
    }

    static void copiar(ApiException e, BindingResult erros) {
        if (e.getCampos().isEmpty()) {
            erros.reject("api", e.getMessage()); // erro geral, ex.: "Instagram inválido"
            return;
        }
        e.getCampos().forEach((campo, mensagem) -> {
            try {
                erros.rejectValue(campo, "api", mensagem);
            } catch (NotReadablePropertyException campoQueNaoEstaNoFormulario) {
                erros.reject("api", mensagem);
            }
        });
    }
}
