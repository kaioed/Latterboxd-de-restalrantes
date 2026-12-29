package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.entity.FotoUsuario;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.FotoUsuarioRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.Iterator;

/**
 * Foto de perfil. Nunca guardamos o arquivo do jeito que chegou: a imagem é lida, recortada
 * no centro para ficar quadrada, reduzida para 320x320 e gravada de novo como JPEG. Isso
 * deixa todas as fotos leves e iguais, e descarta os metadados (EXIF), que podem trazer
 * a localização GPS de onde a foto foi tirada. Um arquivo que não é imagem de verdade
 * (mesmo com extensão .jpg) falha na leitura e é recusado.
 */
@Service
@RequiredArgsConstructor
public class FotoService {

    /** Lado da foto gravada, em pixels. */
    public static final int LADO = 320;
    /** Mais que isso (ex.: 8000x5000) é recusado antes de decodificar, para não estourar a memória. */
    static final long MAXIMO_PIXELS = 40_000_000L;
    /** Cor de fundo para imagens com transparência (PNG/GIF): a "superfície" do tema escuro. */
    private static final Color FUNDO = new Color(0x18, 0x18, 0x1B);

    private final UsuarioRepository usuarios;
    private final FotoUsuarioRepository fotos;

    @Transactional
    public UsuarioResumo salvar(Long usuarioId, MultipartFile arquivo) {
        Usuario usuario = buscarUsuario(usuarioId);
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RegraNegocioException("Escolha uma imagem");
        }
        byte[] jpeg;
        try (InputStream entrada = arquivo.getInputStream()) {
            jpeg = tratar(entrada);
        } catch (IOException e) {
            throw new RegraNegocioException("Não foi possível ler a imagem");
        }
        FotoUsuario foto = fotos.findById(usuarioId).orElseGet(() -> new FotoUsuario(usuarioId));
        foto.setImagem(jpeg);
        foto.setAtualizadaEm(Instant.now());
        fotos.save(foto);
        // O "?v=" muda a cada troca: o navegador pode guardar a foto em cache por dias
        // e mesmo assim busca a nova assim que ela é trocada.
        usuario.setFotoUrl("/usuarios/" + usuarioId + "/foto?v=" + foto.getAtualizadaEm().toEpochMilli());
        return UsuarioResumo.de(usuario);
    }

    @Transactional
    public void remover(Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        fotos.deleteById(usuarioId); // não existir não é erro
        usuario.setFotoUrl(null);
    }

    @Transactional(readOnly = true)
    public byte[] imagem(Long usuarioId) {
        return fotos.findById(usuarioId)
                .map(FotoUsuario::getImagem)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Este usuário não tem foto"));
    }

    private Usuario buscarUsuario(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário " + id + " não encontrado"));
    }

    // ---------- Tratamento da imagem (Java puro, sem bibliotecas) ----------

    /** Lê qualquer JPG, PNG, GIF ou BMP e devolve um JPEG quadrado de LADO x LADO. */
    static byte[] tratar(InputStream entrada) throws IOException {
        BufferedImage original = ler(entrada);
        return paraJpeg(reduzir(recortarQuadrado(original), LADO));
    }

    static BufferedImage ler(InputStream entrada) throws IOException {
        try (ImageInputStream imagem = ImageIO.createImageInputStream(entrada)) {
            Iterator<ImageReader> leitores = imagem == null ? null : ImageIO.getImageReaders(imagem);
            if (leitores == null || !leitores.hasNext()) {
                throw new RegraNegocioException("Formato não suportado. Envie uma foto JPG, PNG ou GIF");
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(imagem, true, true); // true, true: ignora os metadados
                long largura = leitor.getWidth(0);
                long altura = leitor.getHeight(0);
                // Confere o tamanho pelo cabeçalho, antes de decodificar os pixels
                if (largura * altura > MAXIMO_PIXELS) {
                    throw new RegraNegocioException("Imagem grande demais. Use uma foto de até 40 megapixels");
                }
                return leitor.read(0);
            } catch (IOException | RuntimeException e) {
                if (e instanceof RegraNegocioException regra) throw regra;
                throw new RegraNegocioException("O arquivo não é uma imagem válida");
            } finally {
                leitor.dispose();
            }
        }
    }

    /** Corta as sobras da imagem, mantendo o centro, para ela ficar quadrada. */
    static BufferedImage recortarQuadrado(BufferedImage imagem) {
        int lado = Math.min(imagem.getWidth(), imagem.getHeight());
        int x = (imagem.getWidth() - lado) / 2;
        int y = (imagem.getHeight() - lado) / 2;
        return imagem.getSubimage(x, y, lado, lado);
    }

    /**
     * Reduz pela metade várias vezes até chegar perto do tamanho final. Reduzir de uma vez
     * só (4000 -> 320) deixa a foto serrilhada; em etapas o resultado fica suave.
     */
    static BufferedImage reduzir(BufferedImage imagem, int lado) {
        BufferedImage atual = imagem;
        int tamanho = imagem.getWidth();
        do {
            tamanho = Math.max(lado, tamanho / 2);
            atual = desenhar(atual, tamanho, tamanho);
        } while (tamanho > lado);
        return atual;
    }

    /**
     * Para as fotos de avaliação: mantém o formato (sem cortar) e reduz, em etapas, até o lado
     * maior ter no máximo maiorLado. Foto que já é menor só é regravada (perde os metadados).
     */
    static BufferedImage reduzirProporcional(BufferedImage imagem, int maiorLado) {
        int largura = imagem.getWidth();
        int altura = imagem.getHeight();
        double escalaFinal = Math.min(1.0, (double) maiorLado / Math.max(largura, altura));
        int larguraFinal = Math.max(1, (int) Math.round(largura * escalaFinal));
        int alturaFinal = Math.max(1, (int) Math.round(altura * escalaFinal));
        BufferedImage atual = imagem;
        do {
            largura = Math.max(larguraFinal, largura / 2);
            altura = Math.max(alturaFinal, altura / 2);
            atual = desenhar(atual, largura, altura);
        } while (largura > larguraFinal || altura > alturaFinal);
        return atual;
    }

    /** Desenha a imagem numa nova, RGB (sem transparência), com o tamanho pedido. */
    private static BufferedImage desenhar(BufferedImage origem, int largura, int altura) {
        BufferedImage destino = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = destino.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(FUNDO);
            g.fillRect(0, 0, largura, altura);
            g.drawImage(origem, 0, 0, largura, altura, null);
        } finally {
            g.dispose();
        }
        return destino;
    }

    static byte[] paraJpeg(BufferedImage imagem) {
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream saida = ImageIO.createImageOutputStream(bytes)) {
            ImageWriteParam parametros = escritor.getDefaultWriteParam();
            parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parametros.setCompressionQuality(0.85f);
            escritor.setOutput(saida);
            escritor.write(null, new IIOImage(imagem, null, null), parametros);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            escritor.dispose();
        }
        return bytes.toByteArray();
    }
}
