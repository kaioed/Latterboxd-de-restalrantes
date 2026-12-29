package web.restaurante.dto;

import java.time.Instant;

/**
 * Uma notificação (veja NotificacaoResponse na API).
 * tipo: SEGUIU, CURTIU, COMENTOU ou RESPONDEU. avaliacaoId e restaurante vêm vazios em SEGUIU.
 */
public record NotificacaoResponse(Long id, String tipo, UsuarioResumo autor, Long avaliacaoId,
                                  Long restauranteId, String restauranteNome, String trecho,
                                  boolean lida, Instant criadaEm) {

    /** O que aconteceu, para escrever depois do nome de quem fez. */
    public String acao() {
        return switch (tipo) {
            case "SEGUIU" -> "começou a seguir você";
            case "CURTIU" -> "curtiu sua avaliação de";
            case "COMENTOU" -> "comentou na sua avaliação de";
            case "RESPONDEU" -> "também comentou na avaliação de";
            default -> "";
        };
    }

    /** Para onde o aviso leva: o perfil de quem seguiu, ou a avaliação (já na conversa, se foi comentário). */
    public String destino() {
        if (avaliacaoId == null) {
            return "/usuarios/" + autor.id();
        }
        return "/avaliacoes/" + avaliacaoId + (trecho != null ? "#comentarios" : "");
    }
}
