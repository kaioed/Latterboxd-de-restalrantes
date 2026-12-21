package web.restaurante.dto;

import java.time.Instant;

/** Um restaurante como a API devolve (GET /restaurantes). */
public record RestauranteResponse(
        Long id,
        String nome,
        String endereco,
        Double latitude,
        Double longitude,
        TipoComida tipoComida,
        String instagram,
        String instagramUrl,
        UsuarioResumo criadoPor,
        Instant criadoEm,
        String origem,   // "USUARIO" ou "OSM" (importado do OpenStreetMap)
        String osmUrl
) {

    public boolean isImportado() {
        return "OSM".equals(origem);
    }
}
