package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.FeedItemResponse;
import app.lista.restaurantes.dto.PaginaResponse;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.FeedService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/feed")
@RequiredArgsConstructor
public class FeedController {

    private final FeedService service;

    // GET /feed?pagina=0&tamanho=20
    @GetMapping
    public PaginaResponse<FeedItemResponse> feed(@AuthenticationPrincipal Jwt jwt,
                                                 @RequestParam(defaultValue = "0") int pagina,
                                                 @RequestParam(defaultValue = "20") int tamanho) {
        return service.feed(UsuarioLogado.id(jwt), pagina, tamanho);
    }
}
