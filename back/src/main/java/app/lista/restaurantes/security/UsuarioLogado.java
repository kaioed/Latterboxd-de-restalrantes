package app.lista.restaurantes.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Ajuda a tirar o id do usuário de dentro do token recebido. */
public final class UsuarioLogado {

    private UsuarioLogado() {
    }

    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    /** O token foi emitido para o administrador? */
    public static boolean isAdmin(Jwt jwt) {
        return jwt != null && "ADMIN".equals(jwt.getClaimAsString("papel"));
    }
}
