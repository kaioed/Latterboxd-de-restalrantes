package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.AmigoResponse;
import app.lista.restaurantes.dto.ListaItemResponse;
import app.lista.restaurantes.dto.PerfilResponse;
import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Os GET são públicos (veja SecurityConfig). Mesmo assim, se a requisição trouxer
 * um token, o jwt vem preenchido e dá para dizer se "eu sigo" esse perfil.
 */
@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService service;

    // GET /usuarios?busca=kai
    @GetMapping
    public List<UsuarioResumo> buscar(@RequestParam String busca) {
        return service.buscar(busca);
    }

    // GET /usuarios/todos  ->  todas as pessoas do app (menos eu e o admin), quem eu sigo primeiro. Exige login.
    @GetMapping("/todos")
    public List<AmigoResponse> todos(@AuthenticationPrincipal Jwt jwt) {
        return service.todos(UsuarioLogado.id(jwt));
    }

    @GetMapping("/{id}")
    public PerfilResponse perfil(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.perfil(id, jwt == null ? null : UsuarioLogado.id(jwt));
    }

    // GET /usuarios/{id}/lista?status=JA_FUI&tipo=PIZZA
    @GetMapping("/{id}/lista")
    public List<ListaItemResponse> lista(@PathVariable Long id,
                                         @RequestParam(required = false) StatusLista status,
                                         @RequestParam(required = false) TipoComida tipo,
                                         @AuthenticationPrincipal Jwt jwt) {
        return service.lista(id, jwt == null ? null : UsuarioLogado.id(jwt), status, tipo);
    }

    @PostMapping("/{id}/seguir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void seguir(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.seguir(UsuarioLogado.id(jwt), id);
    }

    @DeleteMapping("/{id}/seguir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deixarDeSeguir(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.deixarDeSeguir(UsuarioLogado.id(jwt), id);
    }
}
