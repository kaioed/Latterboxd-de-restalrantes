package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.dto.UsuarioResumo;
import web.restaurante.sessao.Sessao;

import java.io.IOException;
import java.time.Duration;

/**
 * Foto de perfil e fotos das avaliações. A imagem fica na API; este site só repassa: o navegador pede
 * /usuarios/5/foto aqui e nós buscamos na API (o navegador não fala com a API direto).
 */
@Controller
@RequiredArgsConstructor
public class FotoController {

    private final ApiClient api;
    private final Sessao sessao;

    // POST /perfil/foto (multipart/form-data, campo "foto")
    @PostMapping("/perfil/foto")
    public String enviar(@RequestParam(required = false) MultipartFile foto, RedirectAttributes redirect)
            throws IOException {
        if (foto == null || foto.isEmpty()) {
            redirect.addFlashAttribute("aviso", "Escolha uma foto");
        } else {
            try {
                sessao.atualizarUsuario(api.enviarFoto(foto.getBytes()));
                redirect.addFlashAttribute("aviso", "Foto atualizada!");
            } catch (ApiException e) {
                // 400: não era imagem / formato não suportado; 413: grande demais
                if (!e.isErroDoFormulario() && e.getStatus() != 413) {
                    throw e;
                }
                redirect.addFlashAttribute("aviso", e.getMessage());
            }
        }
        return "redirect:/usuarios/" + sessao.getUsuarioId();
    }

    @PostMapping("/perfil/foto/remover")
    public String remover(RedirectAttributes redirect) {
        api.removerFoto();
        var eu = sessao.getUsuarioLogado();
        sessao.atualizarUsuario(new UsuarioResumo(eu.id(), eu.nome(), null));
        redirect.addFlashAttribute("aviso", "Foto removida");
        return "redirect:/usuarios/" + sessao.getUsuarioId();
    }

    // GET /usuarios/5/foto?v=...  ->  image/jpeg (o ?v= muda quando a foto muda, então o cache pode ser longo)
    @GetMapping("/usuarios/{id}/foto")
    public ResponseEntity<byte[]> ver(@PathVariable Long id) {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                    .body(api.foto(id));
        } catch (ApiException e) {
            if (e.getStatus() == 404) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    // GET /avaliacoes/fotos/12  ->  image/jpeg. A foto de um id nunca muda, então o cache pode ser longo.
    @GetMapping("/avaliacoes/fotos/{id}")
    public ResponseEntity<byte[]> verFotoAvaliacao(@PathVariable Long id) {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
                    .body(api.fotoAvaliacao(id));
        } catch (ApiException e) {
            if (e.getStatus() == 404) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }
}
