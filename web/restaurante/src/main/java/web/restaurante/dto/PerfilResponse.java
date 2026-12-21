package web.restaurante.dto;

import java.time.Instant;

/** Perfil público. euSigo vem null quando ninguém está logado. */
public record PerfilResponse(
        Long id,
        String nome,
        String fotoUrl,
        Instant criadoEm,
        long seguidores,
        long seguindo,
        long totalJaFui,
        long totalQueroIr,
        Boolean euSigo
) {

    public UsuarioResumo resumo() {
        return new UsuarioResumo(id, nome, fotoUrl);
    }
}
