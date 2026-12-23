package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.RestauranteRequest;
import app.lista.restaurantes.entity.OrigemRestaurante;
import app.lista.restaurantes.entity.Restaurante;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.AcessoNegadoException;
import app.lista.restaurantes.repository.RestauranteRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Quem pode editar um restaurante (RestauranteService.atualizar). */
class RestauranteServiceTest {

    private final RestauranteRepository repo = mock(RestauranteRepository.class);
    private final RestauranteService service = new RestauranteService(repo, mock(UsuarioRepository.class));
    private final RestauranteRequest dados = new RestauranteRequest(
            "Novo nome", "Rua A, 1", -23.3, -51.1, TipoComida.PIZZA, null, null);

    private Restaurante restaurante(Long autorId, OrigemRestaurante origem) {
        Restaurante r = new Restaurante();
        r.setId(5L);
        r.setNome("Antigo");
        r.setOrigem(origem);
        if (autorId != null) {
            Usuario autor = new Usuario();
            autor.setId(autorId);
            r.setCriadoPor(autor);
        }
        when(repo.findById(5L)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void autorEditaOProprio() {
        restaurante(7L, OrigemRestaurante.USUARIO);
        assertThat(service.atualizar(5L, dados, 7L, false).nome()).isEqualTo("Novo nome");
    }

    @Test
    void outroUsuarioNaoEdita() {
        restaurante(7L, OrigemRestaurante.USUARIO);
        assertThatThrownBy(() -> service.atualizar(5L, dados, 8L, false)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void semAutorSoOAdminEdita() {
        // Antes, qualquer usuário logado editava e virava o "dono"
        Restaurante r = restaurante(null, OrigemRestaurante.USUARIO);
        assertThatThrownBy(() -> service.atualizar(5L, dados, 8L, false)).isInstanceOf(AcessoNegadoException.class);
        assertThat(r.getCriadoPor()).isNull();
    }

    @Test
    void importadoDoOsmSoOAdminEdita() {
        restaurante(7L, OrigemRestaurante.OSM);
        assertThatThrownBy(() -> service.atualizar(5L, dados, 7L, false)).isInstanceOf(AcessoNegadoException.class);
        assertThat(service.atualizar(5L, dados, 1L, true).nome()).isEqualTo("Novo nome");
    }
}
