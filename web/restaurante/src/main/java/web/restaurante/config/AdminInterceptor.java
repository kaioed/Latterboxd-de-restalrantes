package web.restaurante.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import web.restaurante.sessao.Sessao;

/**
 * Páginas do admin. Quem não é admin recebe 404, como se a página não existisse
 * (não contamos que ela existe). A API confere de novo pelo token, então mesmo que
 * alguém burle esta tela, as ações são recusadas lá.
 */
@Component
@RequiredArgsConstructor
public class AdminInterceptor implements HandlerInterceptor {

    private final Sessao sessao;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (sessao.isAdmin()) {
            return true;
        }
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
        return false;
    }
}
