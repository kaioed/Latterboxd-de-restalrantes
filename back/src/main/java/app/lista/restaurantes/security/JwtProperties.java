package app.lista.restaurantes.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Lê o bloco "app.jwt" do application.yml para um objeto.
 *
 * @param segredo   chave usada para assinar os tokens (mínimo 32 caracteres)
 * @param expiracao por quanto tempo um token vale (ex.: 7d, 12h)
 * @param emissor   nome de quem emite o token; conferido ao validar
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String segredo, Duration expiracao, String emissor) {

    public JwtProperties {
        if (segredo == null || segredo.length() < 32) {
            throw new IllegalStateException("app.jwt.segredo precisa ter pelo menos 32 caracteres");
        }
    }
}
