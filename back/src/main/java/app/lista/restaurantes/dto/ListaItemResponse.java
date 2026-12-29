package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Um item da lista, já com os dados do restaurante (para mostrar o pin no mapa).
 * fotos: endereços das fotos tiradas no restaurante (vazio se não tem nenhuma).
 */
public record ListaItemResponse(
        Long id,
        StatusLista status,
        Integer nota,
        String comentario,
        LocalDate dataVisita,
        Instant criadoEm,
        Instant atualizadoEm,
        RestauranteResponse restaurante,
        List<String> fotos
) {

    public static ListaItemResponse de(ListaItem i, List<String> fotos) {
        return new ListaItemResponse(
                i.getId(),
                i.getStatus(),
                i.getNota(),
                i.getComentario(),
                i.getDataVisita(),
                i.getCriadoEm(),
                i.getAtualizadoEm(),
                RestauranteResponse.de(i.getRestaurante()),
                fotos == null ? List.of() : fotos
        );
    }
}
