package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.OrigemRestaurante;
import app.lista.restaurantes.entity.Restaurante;
import app.lista.restaurantes.entity.TipoComida;

import java.time.Instant;

/** O que a API devolve sobre um restaurante. Nunca devolvemos a entidade diretamente. */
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
        OrigemRestaurante origem,
        /** Página do lugar no OpenStreetMap (só nos importados), para dar o crédito dos dados. */
        String osmUrl
) {

    public static RestauranteResponse de(Restaurante r) {
        String url = r.getInstagram() == null ? null : "https://instagram.com/" + r.getInstagram();
        return new RestauranteResponse(
                r.getId(),
                r.getNome(),
                r.getEndereco(),
                r.getLatitude(),
                r.getLongitude(),
                r.getTipoComida(),
                r.getInstagram(),
                url,
                UsuarioResumo.de(r.getCriadoPor()),
                r.getCriadoEm(),
                r.getOrigem(),
                r.getOsmId() == null ? null : "https://www.openstreetmap.org/" + r.getOsmId()
        );
    }
}
