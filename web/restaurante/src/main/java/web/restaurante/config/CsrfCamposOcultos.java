package web.restaurante.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.RequestDataValueProcessor;

import java.util.Map;

/**
 * O Thymeleaf chama este bean (o nome "requestDataValueProcessor" é o que ele procura) em
 * todo <form th:action="...">, e acrescenta os campos devolvidos aqui. Assim todo formulário
 * POST já sai com o campo escondido _csrf, sem precisar lembrar de escrever em cada página.
 *
 * Formulário GET (busca, filtros) NÃO recebe o token: ele iria parar na URL.
 */
@Component("requestDataValueProcessor")
public class CsrfCamposOcultos implements RequestDataValueProcessor {

    /** Marca, durante a montagem de um formulário, que ele é GET. */
    private static final String FORMULARIO_GET = CsrfCamposOcultos.class.getName() + ".get";

    @Override
    public String processAction(HttpServletRequest request, String action, String method) {
        if (method == null || "get".equalsIgnoreCase(method)) {
            request.setAttribute(FORMULARIO_GET, Boolean.TRUE);
        }
        return action;
    }

    @Override
    public Map<String, String> getExtraHiddenFields(HttpServletRequest request) {
        if (Boolean.TRUE.equals(request.getAttribute(FORMULARIO_GET))) {
            request.removeAttribute(FORMULARIO_GET);
            return Map.of();
        }
        return Map.of(Csrf.PARAMETRO, Csrf.token(request));
    }

    @Override
    public String processFormFieldValue(HttpServletRequest request, String name, String value, String type) {
        return value;
    }

    @Override
    public String processUrl(HttpServletRequest request, String url) {
        return url;
    }
}
