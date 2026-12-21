package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;

import java.time.Instant;
import java.time.LocalDate;

/** Um item da lista, já com os dados do restaurante (para mostrar o pin no mapa). */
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

    public static ListaItemResponse de(ListaItem i) {
        return new ListaItemResponse(
                i.getId(),
                i.getStatus(),
                i.getNota(),
                i.getComentario(),
                i.getDataVisita(),
                i.getCriadoEm(),
                i.getAtualizadoEm(),
                RestauranteResponse.de(i.getRestaurante())
        );
    }
}
