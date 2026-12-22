package app.lista.restaurantes.geo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Nominatim: o "geocodificador" do OpenStreetMap.
 * - reverso: coordenada -> "Cambé/PR"
 * - busca:   "Cambé", "PR" -> coordenada
 * - pesquisar: texto livre ("Bar do Zé, Rua X 100, Londrina") -> lugares, com as tags do OSM
 * Regras de uso do servidor público: no máximo 1 requisição por segundo e um User-Agent
 * que identifique o app (https://operations.osmfoundation.org/policies/nominatim/).
 */
@Component
@EnableConfigurationProperties(OsmProperties.class)
public class NominatimClient {

    private final RestClient http;
    private long ultimaChamada = 0;

    public NominatimClient(OsmProperties props) {
        HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
        fabrica.setReadTimeout(Duration.ofSeconds(15));
        this.http = RestClient.builder()
                .baseUrl(props.nominatimUrl())
                .requestFactory(fabrica)
                .defaultHeader(HttpHeaders.USER_AGENT, props.userAgent())
                .defaultHeader(HttpHeaders.ACCEPT_LANGUAGE, "pt-BR")
                .build();
    }

    /** Um lugar encontrado: coordenadas e o nome para mostrar ("Cambé/PR"). */
    public record Lugar(double latitude, double longitude, String cidade) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Resposta(String lat, String lon, Map<String, String> address) {
    }

    public Optional<Lugar> reverso(double latitude, double longitude) {
        esperarVez();
        Resposta r = http.get().uri(u -> u.path("/reverse")
                        .queryParam("format", "jsonv2")
                        .queryParam("lat", latitude).queryParam("lon", longitude)
                        .queryParam("zoom", 10) // nível de cidade
                        .queryParam("addressdetails", 1).build())
                .retrieve().body(Resposta.class);
        return Optional.ofNullable(r).filter(x -> x.address() != null)
                .map(x -> new Lugar(latitude, longitude, nomeDaCidade(x.address())));
    }

    public Optional<Lugar> buscar(String cidade, String uf) {
        esperarVez();
        List<Resposta> r = http.get().uri(u -> u.path("/search")
                        .queryParam("format", "jsonv2")
                        .queryParam("city", cidade).queryParam("state", uf)
                        .queryParam("country", "Brasil")
                        .queryParam("addressdetails", 1).queryParam("limit", 1).build())
                .retrieve().body(new ParameterizedTypeReference<>() {});
        if (r == null || r.isEmpty() || r.getFirst().lat() == null) {
            return Optional.empty();
        }
        Resposta x = r.getFirst();
        String nome = x.address() != null ? nomeDaCidade(x.address()) : cidade + "/" + uf;
        return Optional.of(new Lugar(Double.parseDouble(x.lat()), Double.parseDouble(x.lon()), nome));
    }

    /**
     * Um resultado da pesquisa livre. categoria/tipo dizem o que é ("amenity"/"restaurant",
     * "highway"/"residential" para uma rua...); tags extras trazem cuisine, website, instagram etc.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Resultado(
            String lat, String lon, String name,
            @JsonProperty("category") String categoria,
            @JsonProperty("type") String tipo,
            @JsonProperty("osm_type") String osmTipo,
            @JsonProperty("osm_id") Long osmNumero,
            @JsonProperty("display_name") String nomeCompleto,
            Map<String, String> extratags) {

        public double latitude() {
            return Double.parseDouble(lat);
        }

        public double longitude() {
            return Double.parseDouble(lon);
        }
    }

    /** Pesquisa livre no Brasil (nome de estabelecimento, endereço...). Até "limite" resultados. */
    public List<Resultado> pesquisar(String texto, int limite) {
        esperarVez();
        List<Resultado> r = http.get().uri(u -> u.path("/search")
                        .queryParam("format", "jsonv2")
                        .queryParam("q", texto)
                        .queryParam("countrycodes", "br")
                        .queryParam("extratags", 1)
                        .queryParam("limit", limite).build())
                .retrieve().body(new ParameterizedTypeReference<>() {});
        return r == null ? List.of() : r.stream().filter(x -> x.lat() != null && x.lon() != null).toList();
    }

    /** "Cambé" + "BR-PR" -> "Cambé/PR". */
    private static String nomeDaCidade(Map<String, String> end) {
        String nome = primeiro(end, "city", "town", "village", "municipality", "county", "state");
        String iso = end.getOrDefault("ISO3166-2-lvl4", "");
        String uf = iso.startsWith("BR-") ? iso.substring(3) : end.getOrDefault("country_code", "").toUpperCase(Locale.ROOT);
        String texto = nome == null ? "Local desconhecido" : uf.isEmpty() ? nome : nome + "/" + uf;
        return texto.length() > 120 ? texto.substring(0, 120) : texto;
    }

    private static String primeiro(Map<String, String> m, String... chaves) {
        for (String c : chaves) {
            if (m.get(c) != null && !m.get(c).isBlank()) {
                return m.get(c);
            }
        }
        return null;
    }

    /** No máximo 1 chamada por segundo (regra do servidor público). */
    private synchronized void esperarVez() {
        long espera = ultimaChamada + 1100 - System.currentTimeMillis();
        if (espera > 0) {
            try {
                Thread.sleep(espera);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        ultimaChamada = System.currentTimeMillis();
    }
}
