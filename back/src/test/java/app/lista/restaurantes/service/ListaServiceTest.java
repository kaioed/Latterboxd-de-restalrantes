package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.ListaItemRequest;
import app.lista.restaurantes.entity.Restaurante;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.exception.ConflitoException;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.RestauranteRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListaServiceTest {

    private final ListaItemRepository itens = mock(ListaItemRepository.class);
    private final RestauranteRepository restaurantes = mock(RestauranteRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final ListaService service = new ListaService(itens, restaurantes, usuarios, mock(FotoAvaliacaoService.class));

    @BeforeEach
    void restauranteExiste() {
        Restaurante r = new Restaurante();
        r.setId(10L);
        when(restaurantes.findById(10L)).thenReturn(Optional.of(r));
    }

    @Test
    void jaFuiExigeNota() {
        when(usuarios.findById(1L)).thenReturn(Optional.of(new app.lista.restaurantes.entity.Usuario()));
        assertThatThrownBy(() -> service.adicionar(1L, new ListaItemRequest(10L, StatusLista.JA_FUI, null, null, null)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("nota");
    }

    @Test
    void queroIrNaoTemNotaNemData() {
        when(usuarios.findById(1L)).thenReturn(Optional.of(new app.lista.restaurantes.entity.Usuario()));
        assertThatThrownBy(() -> service.adicionar(1L, new ListaItemRequest(10L, StatusLista.QUERO_IR, 4, null, null)))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> service.adicionar(1L,
                new ListaItemRequest(10L, StatusLista.QUERO_IR, null, null, LocalDate.now())))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void naoAdicionaODuasVezes() {
        when(itens.existsByUsuarioIdAndRestauranteId(1L, 10L)).thenReturn(true);
        assertThatThrownBy(() -> service.adicionar(1L, new ListaItemRequest(10L, StatusLista.QUERO_IR, null, null, null)))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void contaApagadaComTokenAindaValidoDa404() {
        when(usuarios.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.adicionar(1L, new ListaItemRequest(10L, StatusLista.QUERO_IR, null, null, null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void restauranteInexistenteDa404() {
        assertThatThrownBy(() -> service.adicionar(1L, new ListaItemRequest(99L, StatusLista.QUERO_IR, null, null, null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
