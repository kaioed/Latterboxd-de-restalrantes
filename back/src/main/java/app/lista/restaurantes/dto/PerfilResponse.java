package app.lista.restaurantes.dto;

import java.time.Instant;

/**
 * Perfil público de um usuário.
 * euSigo: se quem está olhando segue este usuário; null quando não há ninguém logado.
 */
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
}
