package app.lista.restaurantes.geo;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Bloco "app.osm" do application.yml.
 *
 * @param userAgent    como nos identificamos para os servidores do OpenStreetMap (eles exigem)
 * @param nominatimUrl serviço que transforma coordenada em cidade e cidade em coordenada
 * @param overpassUrls servidores de consulta de dados do OSM; se um estiver ocupado, tenta o próximo
 */
@ConfigurationProperties(prefix = "app.osm")
public record OsmProperties(String userAgent, String nominatimUrl, List<String> overpassUrls) {
}
