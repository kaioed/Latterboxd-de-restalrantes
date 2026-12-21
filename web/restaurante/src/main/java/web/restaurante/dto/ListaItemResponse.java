package web.restaurante.dto;

import java.time.Instant;
import java.time.LocalDate;

/** Um restaurante na lista de alguém, com status, nota e comentário. */
public record ListaItemResponse(
        Long id,
        StatusLista status,
        Integer nota,
        String comentario,
        LocalDate dataVisita,
        Instant criadoEm,
        Instant atualizadoEm,
        RestauranteResponse restaurante
) {
}
