package web.restaurante.dto;

import java.util.Arrays;
import java.util.stream.Collectors;

public record UsuarioResumo(Long id, String nome, String fotoUrl) {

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
