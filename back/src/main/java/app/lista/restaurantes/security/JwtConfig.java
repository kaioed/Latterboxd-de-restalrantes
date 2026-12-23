package app.lista.restaurantes.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Cria o "assinador" (encoder) e o "conferidor" (decoder) de tokens JWT.
 * Os dois usam a mesma chave secreta com HMAC-SHA256 (HS256): como a própria
 * API emite e confere os tokens, não precisamos de par de chaves pública/privada.
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    /** O valor padrão do application.yml: serve só para desenvolvimento. */
    private static final String SEGREDO_DE_DESENVOLVIMENTO = "dev-segredo-local-troque-em-producao-0123456789";

    private final SecretKey chave;
    private final JwtProperties props;

    public JwtConfig(JwtProperties props) {
        this.props = props;
        if (SEGREDO_DE_DESENVOLVIMENTO.equals(props.segredo())) {
            // Esta chave está no git: com ela, qualquer um consegue criar um token de admin válido
            log.warn("JWT_SEGREDO não definido: usando a chave de DESENVOLVIMENTO. Em produção, defina "
                    + "JWT_SEGREDO no .env (gere com: openssl rand -base64 48).");
        }
        this.chave = new SecretKeySpec(props.segredo().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave));
    }

    /** Usado pelo OAuth2 Resource Server para validar o token de cada requisição. */
    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chave)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Confere a validade (expiração) e se o token foi emitido por esta API
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(props.emissor())));
        return decoder;
    }
}
