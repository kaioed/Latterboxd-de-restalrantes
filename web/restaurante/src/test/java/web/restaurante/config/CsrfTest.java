package web.restaurante.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;

class CsrfTest {

    private final CsrfInterceptor interceptor = new CsrfInterceptor();
    private final CsrfCamposOcultos campos = new CsrfCamposOcultos();
    private final MockHttpSession sessao = new MockHttpSession();

    private MockHttpServletRequest pedido(String metodo, String caminho) {
        MockHttpServletRequest r = new MockHttpServletRequest(metodo, caminho);
        r.setSession(sessao);
        return r;
    }

    @Test
    void getPassaSemToken() throws Exception {
        assertThat(interceptor.preHandle(pedido("GET", "/lista"), new MockHttpServletResponse(), null)).isTrue();
    }

    @Test
    void postSemTokenEhRecusado() throws Exception {
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertThat(interceptor.preHandle(pedido("POST", "/lista/1/remover"), resp, null)).isFalse();
        assertThat(resp.getStatus()).isEqualTo(403);
    }

    @Test
    void postComTokenErradoEhRecusado() throws Exception {
        Csrf.token(pedido("GET", "/"));
        MockHttpServletRequest post = pedido("POST", "/lista/1/remover");
        post.addParameter(Csrf.PARAMETRO, "chutado");
        assertThat(interceptor.preHandle(post, new MockHttpServletResponse(), null)).isFalse();
    }

    @Test
    void postComOTokenDaSessaoPassa() throws Exception {
        String token = Csrf.token(pedido("GET", "/"));
        MockHttpServletRequest post = pedido("POST", "/lista/1/remover");
        post.addParameter(Csrf.PARAMETRO, token);
        assertThat(interceptor.preHandle(post, new MockHttpServletResponse(), null)).isTrue();

        MockHttpServletRequest porCabecalho = pedido("POST", "/lista/1/remover");
        porCabecalho.addHeader(Csrf.CABECALHO, token);
        assertThat(interceptor.preHandle(porCabecalho, new MockHttpServletResponse(), null)).isTrue();
    }

    @Test
    void telaDeLoginComTokenVencidoVoltaParaAMesmaTela() throws Exception {
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertThat(interceptor.preHandle(pedido("POST", "/entrar"), resp, null)).isFalse();
        assertThat(resp.getRedirectedUrl()).isEqualTo("/entrar");
    }

    @Test
    void soFormularioPostRecebeOCampoEscondido() {
        MockHttpServletRequest r = pedido("GET", "/");
        campos.processAction(r, "/busca", "get");
        assertThat(campos.getExtraHiddenFields(r)).as("GET: o token iria para a URL").isEmpty();

        campos.processAction(r, "/lista/adicionar", "post");
        assertThat(campos.getExtraHiddenFields(r)).containsEntry(Csrf.PARAMETRO, Csrf.token(r));
    }
}
