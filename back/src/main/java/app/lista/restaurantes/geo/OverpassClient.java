package app.lista.restaurantes.geo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Overpass: serviço que responde consultas sobre os dados do OpenStreetMap.
 * Os servidores públicos às vezes ficam ocupados; por isso tentamos uma lista deles.
 */
@Slf4j
@Component
public class OverpassClient {

    /** Tipos de lugar do OSM que contam como "restaurante" no app. */
    private static final String TIPOS = "^(restaurant|cafe|bar|pub|fast_food|ice_cream)$";

    /** Espera antes de cada rodada de tentativas (a primeira é imediata). */
    private static final long[] ESPERAS_SEGUNDOS = {0, 10, 30};

    private final RestClient http;
    /** Mesmo cliente, mas desiste em 15 s: para a pesquisa do cadastro, com alguém esperando na tela. */
    private final RestClient httpRapido;
    private final List<String> servidores;

    public OverpassClient(OsmProperties props) {
        HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
        fabrica.setReadTimeout(Duration.ofSeconds(120));
        this.http = RestClient.builder()
                .requestFactory(fabrica)
                .defaultHeader(HttpHeaders.USER_AGENT, props.userAgent())
                .build();
        JdkClientHttpRequestFactory fabricaRapida = new JdkClientHttpRequestFactory(cliente);
        fabricaRapida.setReadTimeout(Duration.ofSeconds(15));
        this.httpRapido = RestClient.builder()
                .requestFactory(fabricaRapida)
                .defaultHeader(HttpHeaders.USER_AGENT, props.userAgent())
                .build();
        this.servidores = props.overpassUrls();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Centro(Double lat, Double lon) {
    }

    /** Um lugar do OSM. Pontos ("node") têm lat/lon; prédios e áreas ("way"/"relation") têm center. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Elemento(String type, long id, Double lat, Double lon, Centro center, Map<String, String> tags) {

        public Double latitude() {
            return lat != null ? lat : center != null ? center.lat() : null;
        }

        public Double longitude() {
            return lon != null ? lon : center != null ? center.lon() : null;
        }

        public String tag(String nome) {
            return tags == null ? null : tags.get(nome);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Resposta(List<Elemento> elements, String remark) {
    }

    /**
     * Lugares de comer com nome num raio em volta do ponto.
     * @param soConhecidos true: só os que têm Wikipédia/Wikidata, site ou Instagram (lista menor,
     *                     bom para cidades grandes); false: todos.
     */
    public List<Elemento> buscar(double latitude, double longitude, int raioKm, boolean soConhecidos) {
        String filtroExtra = soConhecidos
                ? "[~\"^(wikidata|wikipedia|website|contact:website|contact:instagram)$\"~\".\"]"
                : "";
        String consulta = String.format(Locale.ROOT,
                "[out:json][timeout:90];nwr[\"amenity\"~\"%s\"][\"name\"]%s(around:%d,%.5f,%.5f);out center tags;",
                TIPOS, filtroExtra, raioKm * 1000, latitude, longitude);
        // Importação em segundo plano: pode esperar e tentar de novo (10 s, depois 30 s),
        // como o próprio Overpass recomenda quando os servidores estão lotados
        return executar(http, consulta, ESPERAS_SEGUNDOS);
    }

    /**
     * Versão rápida para quem está esperando na tela (cadastro do admin): poucos metros em volta
     * de um endereço, uma rodada só pelos servidores, sem esperas.
     */
    public List<Elemento> buscarPerto(double latitude, double longitude, int metros) {
        String consulta = String.format(Locale.ROOT,
                "[out:json][timeout:20];nwr[\"amenity\"~\"%s\"][\"name\"](around:%d,%.6f,%.6f);out center tags;",
                TIPOS, metros, latitude, longitude);
        return executar(httpRapido, consulta, new long[]{0});
    }

    private List<Elemento> executar(RestClient http, String consulta, long[] esperas) {
        // Os servidores públicos vivem lotados: tenta todos; se todos falharem, espera e tenta de novo
        RuntimeException ultimoErro = null;
        for (long espera : esperas) {
            if (espera > 0) {
                log.info("Servidores Overpass ocupados; nova rodada em {} s", espera);
                dormir(espera);
            }
            for (String servidor : servidores) {
                try {
                    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
                    form.add("data", consulta);
                    Resposta r = http.post().uri(servidor)
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .body(form)
                            .retrieve().body(Resposta.class);
                    if (r == null || r.elements() == null) {
                        throw new IllegalStateException("resposta vazia");
                    }
                    // O Overpass pode devolver 200 com um aviso de tempo esgotado no "remark"
                    if (r.remark() != null && r.remark().toLowerCase(Locale.ROOT).contains("error")) {
                        throw new IllegalStateException(r.remark());
                    }
                    return r.elements();
                } catch (RuntimeException e) {
                    log.warn("Overpass {} falhou: {}", servidor, resumo(e));
                    ultimoErro = e;
                }
            }
        }
        throw new IllegalStateException("Todos os servidores Overpass estão ocupados", ultimoErro);
    }

    private static String resumo(Exception e) {
        String m = String.valueOf(e.getMessage()).replace('\n', ' ');
        return m.length() > 150 ? m.substring(0, 150) + "…" : m;
    }

    private static void dormir(long segundos) {
        try {
            Thread.sleep(segundos * 1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
