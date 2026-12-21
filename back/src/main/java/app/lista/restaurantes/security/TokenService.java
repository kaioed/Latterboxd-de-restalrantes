package app.lista.restaurantes.security;

import app.lista.restaurantes.entity.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Gera o token JWT de um usuário que acabou de se registrar ou fazer login. */
@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtEncoder encoder;
    private final JwtProperties props;

    public record TokenGerado(String valor, Instant expiraEm) {
    }

    public TokenGerado gerar(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expira = agora.plus(props.expiracao());

        // "Claims" são os dados dentro do token. Qualquer um consegue LER o conteúdo
        // de um JWT (ele só é assinado, não criptografado), então nada de dados sensíveis aqui.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.emissor())
                .subject(usuario.getId().toString()) // quem é o dono do token
                .issuedAt(agora)
                .expiresAt(expira)
                .claim("nome", usuario.getNome())
                // Tipo de conta. O SecurityConfig transforma em ROLE_ADMIN / ROLE_USUARIO.
                .claim("papel", usuario.getPapel().name())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenGerado(token, expira);
    }
}
