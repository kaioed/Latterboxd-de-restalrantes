package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.NotificacaoResponse;
import app.lista.restaurantes.dto.PaginaResponse;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.NotificacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** As minhas notificações (o id vem do token). */
@RestController
@RequestMapping("/me/notificacoes")
@RequiredArgsConstructor
public class NotificacaoController {

    private final NotificacaoService service;

    // GET /me/notificacoes?pagina=0&tamanho=20  ->  das mais novas para as mais antigas
    @GetMapping
    public PaginaResponse<NotificacaoResponse> listar(@AuthenticationPrincipal Jwt jwt,
                                                      @RequestParam(defaultValue = "0") int pagina,
                                                      @RequestParam(defaultValue = "20") int tamanho) {
        return service.listar(UsuarioLogado.id(jwt), pagina, tamanho);
    }

    // GET /me/notificacoes/nao-lidas  ->  {"total": 3}  (o número do sininho)
    @GetMapping("/nao-lidas")
    public Map<String, Long> naoLidas(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("total", service.naoLidas(UsuarioLogado.id(jwt)));
    }

    // POST /me/notificacoes/lidas  ->  marca todas como lidas
    @PostMapping("/lidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarComoLidas(@AuthenticationPrincipal Jwt jwt) {
        service.marcarComoLidas(UsuarioLogado.id(jwt));
    }
}
