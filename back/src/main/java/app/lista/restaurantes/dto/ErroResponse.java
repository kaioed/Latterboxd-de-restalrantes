package app.lista.restaurantes.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Formato único de erro da API. Exemplo:
 * { "timestamp": "...", "status": 400, "erro": "Dados inválidos",
 *   "mensagem": "...", "caminho": "/restaurantes", "campos": { "nome": "O nome é obrigatório" } }
 */
public record ErroResponse(
        Instant timestamp,
        int status,
        String erro,
        String mensagem,
        String caminho,
        Map<String, String> campos
) {
}
