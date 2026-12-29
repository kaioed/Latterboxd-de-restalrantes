package web.restaurante.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Um restaurante na lista de alguém, com status, nota, comentário e as fotos tiradas lá. */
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
    public ListaItemResponse {
        fotos = fotos == null ? List.of() : List.copyOf(fotos);
    }

    /** O id de uma foto, a partir do endereço dela ("/avaliacoes/fotos/12" -> 12). */
    public static Long idDaFoto(String url) {
        return Long.valueOf(url.substring(url.lastIndexOf('/') + 1));
    }
}
