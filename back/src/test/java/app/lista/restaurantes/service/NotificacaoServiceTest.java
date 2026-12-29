package app.lista.restaurantes.service;

import app.lista.restaurantes.entity.Comentario;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.Notificacao;
import app.lista.restaurantes.entity.TipoNotificacao;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.repository.NotificacaoRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificacaoServiceTest {

    private final NotificacaoRepository repo = mock(NotificacaoRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final NotificacaoService service = new NotificacaoService(repo, usuarios);

    private static final Long DONO = 1L, ANA = 2L, BRUNO = 3L;

    @Test
    void curtirAPropriaAvaliacaoNaoAvisa() {
        service.curtiu(usuario(DONO), item());
        verify(repo, never()).save(any());
    }

    @Test
    void curtirAvisaODono() {
        service.curtiu(usuario(ANA), item());
        var salvo = ArgumentCaptor.forClass(Notificacao.class);
        verify(repo).save(salvo.capture());
        assertThat(salvo.getValue().getDestinatario().getId()).isEqualTo(DONO);
        assertThat(salvo.getValue().getTipo()).isEqualTo(TipoNotificacao.CURTIU);
    }

    @Test
    void comentarioAvisaODonoEQuemJaComentou() {
        // Ana e Bruno já comentaram, e o dono respondeu; agora Bruno comenta de novo
        when(repo.quemComentou(7L)).thenReturn(List.of(ANA, BRUNO, DONO));
        when(usuarios.getReferenceById(ANA)).thenReturn(usuario(ANA));
        service.comentou(new Comentario(usuario(BRUNO), item(), "Também gostei"));

        var salvos = ArgumentCaptor.forClass(Notificacao.class);
        verify(repo, times(2)).save(salvos.capture());
        assertThat(salvos.getAllValues()).extracting(n -> n.getDestinatario().getId() + ":" + n.getTipo())
                .containsExactly(DONO + ":COMENTOU", ANA + ":RESPONDEU"); // Bruno não avisa a si mesmo
    }

    @Test
    void donoRespondendoNaoAvisaASiMesmo() {
        when(repo.quemComentou(7L)).thenReturn(List.of(ANA));
        when(usuarios.getReferenceById(ANA)).thenReturn(usuario(ANA));
        service.comentou(new Comentario(usuario(DONO), item(), "Obrigado!"));

        var salvos = ArgumentCaptor.forClass(Notificacao.class);
        verify(repo, times(1)).save(salvos.capture());
        assertThat(salvos.getValue().getDestinatario().getId()).isEqualTo(ANA);
        assertThat(salvos.getValue().getTipo()).isEqualTo(TipoNotificacao.RESPONDEU);
    }

    private static ListaItem item() {
        ListaItem i = new ListaItem();
        i.setId(7L);
        i.setUsuario(usuario(DONO));
        return i;
    }

    private static Usuario usuario(Long id) {
        Usuario u = new Usuario();
        u.setId(id);
        return u;
    }
}
