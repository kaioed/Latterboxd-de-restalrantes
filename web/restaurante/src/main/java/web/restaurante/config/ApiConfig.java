package web.restaurante.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Cria o RestClient que fala com a API, já apontando para api.url (application.yml). */
@Configuration
public class ApiConfig {

    @Bean
    public RestClient apiRestClient(RestClient.Builder builder, @Value("${api.url}") String url) {
        return builder.baseUrl(url).build();
    }
}
