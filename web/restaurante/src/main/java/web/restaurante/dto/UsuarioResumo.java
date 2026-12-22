package web.restaurante.dto;

import java.io.Serializable;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Serializable: fica guardado na sessão (Sessao), e o servidor grava as sessões em disco ao
 * reiniciar. Sem isso a gravação falhava e todo mundo era deslogado a cada reinício.
 */
public record UsuarioResumo(Long id, String nome, String fotoUrl) implements Serializable {

    /** "Ana Maria Souza" -> "AM", para o círculo do avatar. */
    public String iniciais() {
        if (nome == null || nome.isBlank()) {
            return "?";
        }
        return Arrays.stream(nome.trim().split("\\s+"))
                .limit(2)
                .map(p -> p.substring(0, 1).toUpperCase())
                .collect(Collectors.joining());
    }
}
