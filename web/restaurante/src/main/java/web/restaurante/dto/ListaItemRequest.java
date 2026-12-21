package web.restaurante.dto;

import java.time.LocalDate;

/** Corpo do POST /me/lista. */
public record ListaItemRequest(Long restauranteId, StatusLista status, Integer nota,
                               String comentario, LocalDate dataVisita) {
}
