package web.restaurante.dto;

import java.time.LocalDate;

/** Corpo do PUT /me/lista/{id}. */
public record ListaItemAtualizacaoRequest(StatusLista status, Integer nota,
                                          String comentario, LocalDate dataVisita) {
}
