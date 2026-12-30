package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.AmigoResponse;
import app.lista.restaurantes.entity.Papel;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.SeguidorRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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

    @Test
    void buscaSoProcuraUsuariosNormais() {
        when(usuarios.findTop20ByPapelAndNomeContainingIgnoreCaseOrderByNomeAsc(Papel.USUARIO, "adm"))
                .thenReturn(List.of(usuario(2L, "Ademir")));

        assertThat(service.buscar(" adm ")).extracting(u -> u.nome()).containsExactly("Ademir");
    }

    @Test
    void perfilListaESeguirDoAdminDao404ParaOsOutros() {
        Usuario admin = usuario(9L, "Administrador");
        admin.setPapel(Papel.ADMIN);
        when(usuarios.findById(9L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.perfil(9L, 1L)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.perfil(9L, null)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.lista(9L, 1L, null, null)).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.seguir(1L, 9L)).isInstanceOf(RecursoNaoEncontradoException.class);
        verify(seguidores, never()).save(any());
    }

    @Test
    void oAdminVeOProprioPerfil() {
        Usuario admin = usuario(9L, "Administrador");
        admin.setPapel(Papel.ADMIN);
        when(usuarios.findById(9L)).thenReturn(Optional.of(admin));

        assertThat(service.perfil(9L, 9L).nome()).isEqualTo("Administrador");
    }

    private static Usuario usuario(Long id, String nome) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNome(nome);
        return u;
    }
}
