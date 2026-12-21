package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.Papel;

import java.time.Instant;

/**
 * Resposta do login e do registro. O front guarda o token e o envia
 * em toda requisição protegida no cabeçalho:  Authorization: Bearer <token>
 * localizacao: onde a pessoa está (null se ainda não informou).
 * papel diz ao front o que mostrar (ex.: o menu Admin). Quem decide de verdade é a API.
 */
public record TokenResponse(String token, String tipo, Instant expiraEm, UsuarioResumo usuario, Papel papel,
                            LocalizacaoResponse localizacao) {
}
