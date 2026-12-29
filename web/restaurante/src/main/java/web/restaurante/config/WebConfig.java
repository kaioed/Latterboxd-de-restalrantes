package web.restaurante.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;
    private final AdminInterceptor adminInterceptor;
    private final CsrfInterceptor csrfInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // O site inteiro exige login. Só estas páginas (e o CSS/JS) abrem sem estar logado.
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/entrar", "/cadastrar",
                        "/esqueci-senha", "/redefinir-senha",
                        "/css/**", "/js/**", "/img/**", "/fonts/**", "/favicon.ico", "/manifest.json",
                        "/error",
                        "/actuator/health"); // o Render confere por aqui se o site está de pé

        // Todo POST precisa do token CSRF (o login vem antes: sem login, já foi para /entrar)
        registry.addInterceptor(csrfInterceptor).addPathPatterns("/**");

        // Só o administrador
        registry.addInterceptor(adminInterceptor).addPathPatterns(
                "/admin", "/admin/**",
                "/restaurantes/*/excluir",
                // Cadastrar restaurante: a tela (GET /restaurantes/novo) e o envio (POST /restaurantes)
                "/restaurantes/novo", "/restaurantes");
    }
}
