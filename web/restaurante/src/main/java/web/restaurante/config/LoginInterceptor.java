package web.restaurante.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.UriComponentsBuilder;
import web.restaurante.sessao.Sessao;

/**
 * Roda antes de todos os controllers, menos nas páginas públicas (lista em WebConfig).
 * Sem login: manda para /entrar?voltar=<página pedida>, para voltar depois de entrar.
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
        String destino = "/entrar";
        if ("GET".equals(request.getMethod())) {
            String pedida = request.getRequestURI()
                    + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
            // Pedindo a página inicial não precisa do "voltar": depois do login já vai para ela
            if (!"/".equals(pedida)) {
                destino = UriComponentsBuilder.fromPath("/entrar").queryParam("voltar", pedida).encode().toUriString();
            }
        }
        response.sendRedirect(request.getContextPath() + destino);
        return false;
    }
}
