package web.restaurante.dto;

import java.time.Instant;

/** Uma conta na tabela do painel do admin (GET /admin/usuarios). */
public record UsuarioAdmin(Long id, String nome, String email, String papel, Instant criadoEm) {

    public boolean isAdmin() {
        return "ADMIN".equals(papel);
    }
}
