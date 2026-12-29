package web.restaurante.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import web.restaurante.sessao.Sessao;

/**
 * Roda antes de todos os controllers, menos nas páginas públicas (lista em WebConfig).
 * Sem login: manda para /entrar. Depois de entrar, a pessoa vai para a Minha lista (veja AuthController).
 */
@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private final Sessao sessao;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (sessao.isLogado()) {
            return true;
        }
        response.sendRedirect(request.getContextPath() + "/entrar"); // depois do login abre a Minha lista
        return false;
    }
}
