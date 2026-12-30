package web.restaurante.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nomes das cidades de cada estado, para as sugestões da tela "Onde você está?".
 * Vêm da API pública de localidades do IBGE (sem chave), que lista todos os municípios do Brasil.
 * Cada estado é buscado uma vez só e fica guardado na memória: os municípios quase nunca mudam.
 * Se o IBGE estiver fora do ar, devolve lista vazia e a pessoa ainda pode digitar a cidade.
 */
@Slf4j
@Component
public class CidadesIbge {

    private final RestClient ibge;
    private final Map<String, List<String>> porUf = new ConcurrentHashMap<>();

    public CidadesIbge(RestClient.Builder builder,
                       @Value("${ibge.url:https://servicodados.ibge.gov.br}") String url) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        this.ibge = builder.baseUrl(url).requestFactory(fabrica).build();
    }

    /** @param uf sigla já conferida (ex.: "PR") */
    public List<String> doEstado(String uf) {
        List<String> guardadas = porUf.get(uf);
        if (guardadas != null) {
            return guardadas;
        }
        try {
            List<Municipio> municipios = ibge.get()
                    .uri("/api/v1/localidades/estados/{uf}/municipios?orderBy=nome", uf)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            List<String> nomes = municipios == null ? List.of()
                    : municipios.stream().map(Municipio::nome).filter(Objects::nonNull).toList();
            if (!nomes.isEmpty()) {
                porUf.put(uf, nomes); // lista vazia não fica guardada: na próxima vez tenta de novo
            }
            return nomes;
        } catch (RestClientException e) {
            log.warn("Não consegui buscar as cidades de {} no IBGE: {}", uf, e.getMessage());
            return List.of();
        }
    }

    /** Só o nome interessa; os outros campos do IBGE (id, microrregião...) são ignorados. */
    record Municipio(String nome) {
    }
}
