package app.lista.restaurantes.service;

import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.FotoAvaliacaoRepository;
import app.lista.restaurantes.repository.ListaItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FotoAvaliacaoServiceTest {

    private final FotoAvaliacaoRepository fotos = mock(FotoAvaliacaoRepository.class);
    private final ListaItemRepository lista = mock(ListaItemRepository.class);
    private final FotoAvaliacaoService service = new FotoAvaliacaoService(fotos, lista);

    @Test
    void itemDeOutraPessoaNaoEncontrado() {
        when(lista.findByIdAndUsuarioId(7L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.adicionar(1L, 7L, List.of(foto())))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void queroIrNaoTemFotos() throws IOException {
        when(lista.findByIdAndUsuarioId(7L, 1L)).thenReturn(Optional.of(item(StatusLista.QUERO_IR)));
        assertThatThrownBy(() -> service.adicionar(1L, 7L, List.of(foto())))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("Já fui");
    }

    @Test
    void noMaximoQuatroPorAvaliacao() throws IOException {
        when(lista.findByIdAndUsuarioId(7L, 1L)).thenReturn(Optional.of(item(StatusLista.JA_FUI)));
        when(fotos.countByListaItemId(7L)).thenReturn(3L);
        assertThatThrownBy(() -> service.adicionar(1L, 7L, List.of(foto(), foto())))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("no máximo 4");
        verify(fotos, never()).save(any());
    }

    @Test
    void arquivoQueNaoEImagemNaoSalvaNenhuma() throws IOException {
        when(lista.findByIdAndUsuarioId(7L, 1L)).thenReturn(Optional.of(item(StatusLista.JA_FUI)));
        MultipartFile falsa = new MockMultipartFile("fotos", "x.jpg", "image/jpeg", "não sou imagem".getBytes());
        assertThatThrownBy(() -> service.adicionar(1L, 7L, List.of(foto(), falsa)))
                .isInstanceOf(RegraNegocioException.class);
        verify(fotos, never()).save(any());
    }

    @Test
    void salvaCadaFoto() throws IOException {
        when(lista.findByIdAndUsuarioId(7L, 1L)).thenReturn(Optional.of(item(StatusLista.JA_FUI)));
        service.adicionar(1L, 7L, List.of(foto(), foto()));
        verify(fotos, times(2)).save(any());
    }

    @Test
    void reduzSemCortar() {
        BufferedImage deitada = FotoService.reduzirProporcional(new BufferedImage(4000, 3000, BufferedImage.TYPE_INT_RGB), 1600);
        assertThat(deitada.getWidth()).isEqualTo(1600);
        assertThat(deitada.getHeight()).isEqualTo(1200);

        BufferedImage pequena = FotoService.reduzirProporcional(new BufferedImage(300, 500, BufferedImage.TYPE_INT_RGB), 1600);
        assertThat(pequena.getWidth()).isEqualTo(300); // menor que o limite: não aumenta
        assertThat(pequena.getHeight()).isEqualTo(500);
    }

    private static ListaItem item(StatusLista status) {
        ListaItem i = new ListaItem();
        i.setId(7L);
        i.setStatus(status);
        return i;
    }

    private static MultipartFile foto() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return new MockMultipartFile("fotos", "foto.png", "image/png", bytes.toByteArray());
    }
}
