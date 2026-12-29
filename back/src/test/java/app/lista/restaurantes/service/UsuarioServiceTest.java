package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.AmigoResponse;
import app.lista.restaurantes.entity.Papel;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.SeguidorRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsuarioServiceTest {

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final SeguidorRepository seguidores = mock(SeguidorRepository.class);
    private final UsuarioService service = new UsuarioService(
            usuarios, seguidores, mock(ListaItemRepository.class), mock(ListaService.class),
            mock(NotificacaoService.class));

    @Test
    void amigosSemEuMesmoEComQuemEuSigoPrimeiro() {
        // O repositório já devolve em ordem de nome
        when(usuarios.findByPapelOrderByNomeAsc(Papel.USUARIO))
                .thenReturn(List.of(usuario(2L, "Ana"), usuario(1L, "Eu"), usuario(3L, "Bruno"), usuario(4L, "Carla")));
        when(seguidores.idsQueSegue(1L)).thenReturn(Set.of(4L));

        List<AmigoResponse> amigos = service.todos(1L);

        assertThat(amigos).extracting(AmigoResponse::nome).containsExactly("Carla", "Ana", "Bruno");
        assertThat(amigos.get(0).euSigo()).isTrue();
        assertThat(amigos.get(1).euSigo()).isFalse();
    }

    private static Usuario usuario(Long id, String nome) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNome(nome);
        return u;
    }
}
