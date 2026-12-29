package app.lista.restaurantes.service;

import app.lista.restaurantes.entity.Comentario;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.AcessoNegadoException;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.ComentarioRepository;
import app.lista.restaurantes.repository.CurtidaRepository;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InteracaoServiceTest {

    private final ListaItemRepository lista = mock(ListaItemRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final CurtidaRepository curtidas = mock(CurtidaRepository.class);
    private final ComentarioRepository comentarios = mock(ComentarioRepository.class);
    private final InteracaoService service = new InteracaoService(lista, usuarios, curtidas, comentarios,
            mock(FotoAvaliacaoService.class), mock(NotificacaoService.class));

    private static final Long DONO = 1L, AUTOR = 2L, OUTRA = 3L;

    @Test
    void queroIrNaoRecebeCurtida() {
        when(lista.findComUsuarioById(7L)).thenReturn(Optional.of(item(StatusLista.QUERO_IR)));
        assertThatThrownBy(() -> service.curtir(OUTRA, 7L)).isInstanceOf(RecursoNaoEncontradoException.class);
        verify(curtidas, never()).saveAndFlush(any());
    }

    @Test
    void curtirDuasVezesNaoDuplica() {
        when(lista.findComUsuarioById(7L)).thenReturn(Optional.of(item(StatusLista.JA_FUI)));
        when(curtidas.existsByUsuarioIdAndListaItemId(OUTRA, 7L)).thenReturn(true);
        service.curtir(OUTRA, 7L);
        verify(curtidas, never()).saveAndFlush(any());
    }

    @Test
    void comentarioEmBrancoRecusado() {
        when(lista.findComUsuarioById(7L)).thenReturn(Optional.of(item(StatusLista.JA_FUI)));
        assertThatThrownBy(() -> service.comentar(OUTRA, 7L, "   ")).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void quemPodeApagarUmComentario() {
        ListaItem item = item(StatusLista.JA_FUI);
        Comentario c = new Comentario(usuario(AUTOR), item, "oi");
        assertThat(InteracaoService.podeApagar(c, item, AUTOR, false)).isTrue();  // quem escreveu
        assertThat(InteracaoService.podeApagar(c, item, DONO, false)).isTrue();   // dono da avaliação
        assertThat(InteracaoService.podeApagar(c, item, OUTRA, true)).isTrue();   // admin
        assertThat(InteracaoService.podeApagar(c, item, OUTRA, false)).isFalse(); // mais ninguém
    }

    @Test
    void outraPessoaNaoApaga() {
        ListaItem item = item(StatusLista.JA_FUI);
        Comentario c = new Comentario(usuario(AUTOR), item, "oi");
        when(comentarios.findByIdAndListaItemId(5L, 7L)).thenReturn(Optional.of(c));
        assertThatThrownBy(() -> service.apagarComentario(OUTRA, false, 7L, 5L))
                .isInstanceOf(AcessoNegadoException.class);
        verify(comentarios, never()).delete(any());
    }

    @Test
    void resumoDeVariasAvaliacoes() {
        when(curtidas.contar(List.of(7L, 8L))).thenReturn(List.<Object[]>of(new Object[] {7L, 3L}));
        when(comentarios.contar(List.of(7L, 8L))).thenReturn(List.<Object[]>of(new Object[] {8L, 2L}));
        when(curtidas.curtidasPor(OUTRA, List.of(7L, 8L))).thenReturn(Set.of(7L));

        var r = service.resumo(List.of(7L, 8L), OUTRA);

        assertThat(r.get(7L).curtidas()).isEqualTo(3);
        assertThat(r.get(7L).euCurti()).isTrue();
        assertThat(r.get(8L).curtidas()).isZero();
        assertThat(r.get(8L).comentarios()).isEqualTo(2);
        assertThat(service.resumo(List.of(), OUTRA)).isEqualTo(Map.of());
    }

    private static ListaItem item(StatusLista status) {
        ListaItem i = new ListaItem();
        i.setId(7L);
        i.setStatus(status);
        i.setUsuario(usuario(DONO));
        return i;
    }

    private static Usuario usuario(Long id) {
        Usuario u = new Usuario();
        u.setId(id);
        return u;
    }
}
