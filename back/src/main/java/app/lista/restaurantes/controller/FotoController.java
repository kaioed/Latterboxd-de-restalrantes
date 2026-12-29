package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.FotoAvaliacaoService;
import app.lista.restaurantes.service.FotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

/**
 * Foto de perfil: enviar e remover a minha; ver a de qualquer pessoa (público).
 * E ver as fotos das avaliações (enviar e remover ficam em MinhaListaController).
 */
@RestController
@RequiredArgsConstructor
public class FotoController {

    private final FotoService service;
    private final FotoAvaliacaoService fotoAvaliacaoService;

    // POST /me/foto  (multipart/form-data, campo "foto")  ->  meu resumo com o novo fotoUrl
    @PostMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UsuarioResumo enviar(@RequestPart("foto") MultipartFile foto, @AuthenticationPrincipal Jwt jwt) {
        return service.salvar(UsuarioLogado.id(jwt), foto);
    }

    @DeleteMapping("/me/foto")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@AuthenticationPrincipal Jwt jwt) {
        service.remover(UsuarioLogado.id(jwt));
    }

    // GET /usuarios/{id}/foto  ->  image/jpeg. Pode ficar em cache: o endereço muda (?v=) quando a foto muda.
    @GetMapping("/usuarios/{id}/foto")
    public ResponseEntity<byte[]> ver(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                .body(service.imagem(id));
    }

    // GET /avaliacoes/fotos/{id}  ->  image/jpeg. Uma foto nunca muda (trocar = apagar e enviar outra,
    // que ganha outro id), então o navegador pode guardar por muito tempo.
    @GetMapping("/avaliacoes/fotos/{id}")
    public ResponseEntity<byte[]> verFotoAvaliacao(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
                .body(fotoAvaliacaoService.imagem(id));
    }
}
