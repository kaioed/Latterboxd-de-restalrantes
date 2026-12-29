package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.ComentarioRequest;
import app.lista.restaurantes.dto.ComentarioResponse;
import app.lista.restaurantes.dto.FeedItemResponse;
import app.lista.restaurantes.dto.InteracaoResponse;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.InteracaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Uma avaliação ("Já fui") de alguém: ver, curtir e comentar. Tudo exige login.
 * O {id} é o id do item da lista (o mesmo que aparece em "avaliacao.id" no feed).
 */
@RestController
@RequestMapping("/avaliacoes/{id}")
@RequiredArgsConstructor
public class AvaliacaoController {

    private final InteracaoService service;

    @GetMapping
    public FeedItemResponse ver(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.avaliacao(UsuarioLogado.id(jwt), id);
    }

    // PUT /avaliacoes/7/curtida curte; DELETE descurte. Repetir não muda nada (dá para clicar duas vezes).
    @PutMapping("/curtida")
    public InteracaoResponse curtir(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.curtir(UsuarioLogado.id(jwt), id);
    }

    @DeleteMapping("/curtida")
    public InteracaoResponse descurtir(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.descurtir(UsuarioLogado.id(jwt), id);
    }

    @GetMapping("/comentarios")
    public List<ComentarioResponse> comentarios(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.comentarios(UsuarioLogado.id(jwt), UsuarioLogado.isAdmin(jwt), id);
    }

    @PostMapping("/comentarios")
    @ResponseStatus(HttpStatus.CREATED)
    public ComentarioResponse comentar(@PathVariable Long id, @Valid @RequestBody ComentarioRequest dados,
                                       @AuthenticationPrincipal Jwt jwt) {
        return service.comentar(UsuarioLogado.id(jwt), id, dados.texto());
    }

    @DeleteMapping("/comentarios/{comentarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void apagarComentario(@PathVariable Long id, @PathVariable Long comentarioId,
                                 @AuthenticationPrincipal Jwt jwt) {
        service.apagarComentario(UsuarioLogado.id(jwt), UsuarioLogado.isAdmin(jwt), id, comentarioId);
    }
}
