package web.restaurante.dto;

import java.time.Instant;

/** Resposta do login e do cadastro na API. papel: "USUARIO" ou "ADMIN". */
public record TokenResponse(String token, String tipo, Instant expiraEm, UsuarioResumo usuario, String papel,
                            Localizacao localizacao) {
}
