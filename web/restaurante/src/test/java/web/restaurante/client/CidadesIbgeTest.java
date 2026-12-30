package web.restaurante.client;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** Um servidor HTTP de mentira faz o papel do IBGE (sem internet). */
class CidadesIbgeTest {

    private HttpServer servidor;
    private final AtomicInteger pedidos = new AtomicInteger();
    private volatile int status = 200;

    @BeforeEach
    void subir() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/api/v1/localidades/estados/", troca -> {
            pedidos.incrementAndGet();
            byte[] corpo = (status == 200
                    ? "[{\"id\":4101408,\"nome\":\"Apucarana\",\"microrregiao\":{}},{\"id\":4113700,\"nome\":\"Londrina\"}]"
                    : "erro").getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(status, corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.start();
    }

    @AfterEach
    void descer() {
        servidor.stop(0);
    }

    private CidadesIbge cliente() {
        return new CidadesIbge(RestClient.builder(), "http://127.0.0.1:" + servidor.getAddress().getPort());
    }

    @Test
    void devolveSoOsNomesEGuardaOEstadoNaMemoria() {
        CidadesIbge cidades = cliente();

        assertThat(cidades.doEstado("PR")).containsExactly("Apucarana", "Londrina");
        assertThat(cidades.doEstado("PR")).containsExactly("Apucarana", "Londrina");
        assertThat(pedidos.get()).isEqualTo(1); // a segunda vez veio da memória
    }

    @Test
    void ibgeForaDoArDaListaVaziaENaoGuardaOErro() {
        CidadesIbge cidades = cliente();
        status = 503;

        assertThat(cidades.doEstado("PR")).isEmpty();

        status = 200;
        assertThat(cidades.doEstado("PR")).containsExactly("Apucarana", "Londrina");
        assertThat(pedidos.get()).isEqualTo(2);
    }
}
