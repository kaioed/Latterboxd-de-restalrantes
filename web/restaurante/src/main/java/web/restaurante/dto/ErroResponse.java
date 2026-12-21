package web.restaurante.dto;

import java.time.Instant;
import java.util.Map;

/** Formato de erro da API: { status, mensagem, campos: { nome: "O nome é obrigatório" } } */
public record ErroResponse(Instant timestamp, int status, String erro, String mensagem,
                           String caminho, Map<String, String> campos) {
}
