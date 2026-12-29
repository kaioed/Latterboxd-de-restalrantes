package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.ResumoNotasResponse;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.RestauranteRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class AvaliacoesRestauranteServiceTest {

    @Test
    void mediaComUmaCasaDecimal() {
        // duas notas 5, uma nota 3 -> (5 + 5 + 3) / 3 = 4,333... -> 4,3
        ResumoNotasResponse r = AvaliacoesRestauranteService.calcular(new long[] {0, 0, 1, 0, 2}, 4);
        assertThat(r.media()).isEqualTo(4.3);
        assertThat(r.avaliacoes()).isEqualTo(3);
        assertThat(r.queremIr()).isEqualTo(4);
        assertThat(r.porNota()).containsExactly(0L, 0L, 1L, 0L, 2L);
    }

    @Test
    void semAvaliacaoNaoTemMedia() {
        ResumoNotasResponse r = AvaliacoesRestauranteService.calcular(new long[5], 0);
        assertThat(r.media()).isNull();
        assertThat(r.avaliacoes()).isZero();
    }

    @Test
    void restauranteQueNaoExiste() {
        var service = new AvaliacoesRestauranteService(mock(ListaItemRepository.class),
                mock(RestauranteRepository.class), mock(FotoAvaliacaoService.class), mock(InteracaoService.class));
        assertThatThrownBy(() -> service.buscar(99L, null, 0, 10)).isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
