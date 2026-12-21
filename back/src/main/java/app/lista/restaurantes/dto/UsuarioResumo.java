package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.Usuario;

/** Dados públicos de um usuário, usados dentro de outras respostas. Não inclui o e-mail. */
public record UsuarioResumo(Long id, String nome, String fotoUrl) {

    public static UsuarioResumo de(Usuario u) {
        return u == null ? null : new UsuarioResumo(u.getId(), u.getNome(), u.getFotoUrl());
    }
}
