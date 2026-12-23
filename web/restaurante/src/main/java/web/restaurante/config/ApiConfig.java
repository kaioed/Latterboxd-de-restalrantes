package web.restaurante.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/** Cria o RestClient que fala com a API, já apontando para api.url (application.yml). */
@Configuration
public class ApiConfig {

    /**
     * Sem tempo limite, uma API travada prenderia a página (e uma linha do servidor) para sempre.
     * conexão: quanto esperar para conectar; resposta: quanto esperar a resposta. A resposta tem
     * folga porque a pesquisa do admin no OpenStreetMap pode levar uns 30 segundos.
     * Estourou: vira ResourceAccessException, e o WebAdvice mostra "não consegui falar com a API".
     */
    @Bean
    public RestClient apiRestClient(RestClient.Builder builder,
                                    @Value("${api.url}") String url,
                                    @Value("${api.timeout.conexao:5s}") Duration conexao,
                                    @Value("${api.timeout.resposta:60s}") Duration resposta) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(conexao).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(resposta);
        return builder.baseUrl(url).requestFactory(fabrica).build();
    }
}
