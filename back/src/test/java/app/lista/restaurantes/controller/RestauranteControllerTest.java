package app.lista.restaurantes.controller;

import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.service.AvaliacoesRestauranteService;
import app.lista.restaurantes.service.RestauranteService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/** Validação dos parâmetros da busca de restaurantes. */
class RestauranteControllerTest {

    private final RestauranteController controller = new RestauranteController(
            mock(RestauranteService.class), mock(AvaliacoesRestauranteService.class));

    @Test
    void latSemLngEhRecusada() {
        assertThatThrownBy(() -> controller.listar(null, null, -23.3, null, null))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void coordenadaForaDoMapaEhRecusada() {
        assertThatThrownBy(() -> controller.listar(null, null, 123.0, -51.0, 20.0))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> controller.sugestoes("pizza", -23.0, 500.0, 8))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void raioSemCoordenadasEhRecusado() {
        assertThatThrownBy(() -> controller.listar(null, null, null, null, 20.0))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void buscaLongaDemaisEhRecusada() {
        assertThatThrownBy(() -> controller.listar(null, "x".repeat(101), null, null, null))
                .isInstanceOf(RegraNegocioException.class);
    }
}
