package web.restaurante.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Proteção contra CSRF ("falsificação de requisição"): um site malicioso aberto em outra aba
 * poderia montar um formulário que envia um POST para cá (ex.: "remover da lista") usando o
 * cookie de login de quem está navegando.
 *
 * Defesa: cada sessão ganha um token aleatório. Todo formulário POST leva esse token num
 * campo escondido "_csrf" (posto sozinho pelo CsrfCamposOcultos) e o CsrfInterceptor recusa
 * POST sem ele. O outro site não consegue ler o token, então não consegue montar o pedido.
 * O cookie SameSite=Lax (application.yml) continua como segunda barreira.
 */
public final class Csrf {

    public static final String PARAMETRO = "_csrf";
    public static final String CABECALHO = "X-CSRF-Token";
    private static final String ATRIBUTO = Csrf.class.getName();
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Csrf() {
    }

    /** O token da sessão; cria a sessão e o token se ainda não existirem. */
    public static String token(HttpServletRequest request) {
        HttpSession sessao = request.getSession(true);
        String token = (String) sessao.getAttribute(ATRIBUTO);
        if (token == null) {
            byte[] bytes = new byte[32];
            ALEATORIO.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            sessao.setAttribute(ATRIBUTO, token); // String é Serializable: sobrevive ao reinício
        }
        return token;
    }

    /** O pedido trouxe (no formulário ou no cabeçalho) o mesmo token da sessão? */
    public static boolean valido(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        String esperado = sessao == null ? null : (String) sessao.getAttribute(ATRIBUTO);
        String recebido = request.getParameter(PARAMETRO);
        if (recebido == null) {
            recebido = request.getHeader(CABECALHO);
        }
        // MessageDigest.isEqual compara em tempo constante (não dá pistas pelo tempo da resposta)
        return esperado != null && recebido != null
                && MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8), recebido.getBytes(StandardCharsets.UTF_8));
    }
}
