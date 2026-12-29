package app.lista.restaurantes.service;

import app.lista.restaurantes.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FotoServiceTest {

    @Test
    void fotoRetangularViraJpegQuadradoComOCentro() throws IOException {
        // 800x400: faixa vermelha no centro, azul nas laterais (que devem ser cortadas)
        BufferedImage foto = new BufferedImage(800, 400, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 800; x++) {
            for (int y = 0; y < 400; y++) {
                foto.setRGB(x, y, (x >= 200 && x < 600 ? Color.RED : Color.BLUE).getRGB());
            }
        }

        byte[] resultado = FotoService.tratar(new ByteArrayInputStream(png(foto)));

        assertThat(resultado[0] & 0xFF).isEqualTo(0xFF); // começa como JPEG (FF D8)
        assertThat(resultado[1] & 0xFF).isEqualTo(0xD8);
        BufferedImage lida = ImageIO.read(new ByteArrayInputStream(resultado));
        assertThat(lida.getWidth()).isEqualTo(FotoService.LADO);
        assertThat(lida.getHeight()).isEqualTo(FotoService.LADO);
        Color canto = new Color(lida.getRGB(5, 5));
        assertThat(canto.getRed()).isGreaterThan(200); // só sobrou o centro vermelho
        assertThat(canto.getBlue()).isLessThan(60);
    }

    @Test
    void fotoPequenaTambemFicaComOTamanhoPadrao() throws IOException {
        byte[] resultado = FotoService.tratar(new ByteArrayInputStream(png(new BufferedImage(50, 80, BufferedImage.TYPE_INT_RGB))));
        assertThat(ImageIO.read(new ByteArrayInputStream(resultado)).getWidth()).isEqualTo(FotoService.LADO);
    }

    @Test
    void arquivoQueNaoEImagemERecusado() {
        byte[] texto = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> FotoService.tratar(new ByteArrayInputStream(texto)))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void imagemCortadaNoMeioERecusada() throws IOException {
        byte[] inteira = png(new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB));
        byte[] metade = java.util.Arrays.copyOf(inteira, 60);
        assertThatThrownBy(() -> FotoService.tratar(new ByteArrayInputStream(metade)))
                .isInstanceOf(RegraNegocioException.class);
    }

    private static byte[] png(BufferedImage imagem) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(imagem, "png", bytes);
        return bytes.toByteArray();
    }
}
