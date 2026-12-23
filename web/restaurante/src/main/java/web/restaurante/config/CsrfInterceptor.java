package web.restaurante.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.util.Set;

/** Recusa POST (e PUT/PATCH/DELETE) sem o token CSRF certo. Veja Csrf. */
@Component
public class CsrfInterceptor implements HandlerInterceptor {

    private static final Set<String> SEGUROS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    /** Telas públicas: com o token vencido, volta para a mesma tela em vez de mostrar erro. */
    private static final Set<String> TELAS_PUBLICAS = Set.of("/entrar", "/cadastrar", "/esqueci-senha", "/redefinir-senha");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (SEGUROS.contains(request.getMethod()) || Csrf.valido(request)) {
            return true;
        }
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        if (TELAS_PUBLICAS.contains(caminho)) {
            // Caso comum: a página ficou aberta até a sessão vencer. Pede para tentar de novo.
            FlashMap aviso = RequestContextUtils.getOutputFlashMap(request); // existe dentro do DispatcherServlet
            if (aviso != null) {
                aviso.put("aviso", "A página ficou aberta por muito tempo. Tente de novo.");
                RequestContextUtils.saveOutputFlashMap(caminho, request, response);
            }
            response.sendRedirect(request.getContextPath() + caminho);
            return false;
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN,
                "Este formulário expirou. Recarregue a página e tente de novo.");
        return false;
    }
}
