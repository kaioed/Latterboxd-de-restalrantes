package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.Papel;
import app.lista.restaurantes.entity.Usuario;

import java.time.Instant;

/** Linha da tabela de contas do painel do admin. Inclui o e-mail, por isso só o admin vê. */
public record UsuarioAdminResponse(Long id, String nome, String email, Papel papel, Instant criadoEm) {

    public static UsuarioAdminResponse de(Usuario u) {
        return new UsuarioAdminResponse(u.getId(), u.getNome(), u.getEmail(), u.getPapel(), u.getCriadoEm());
    }
}
