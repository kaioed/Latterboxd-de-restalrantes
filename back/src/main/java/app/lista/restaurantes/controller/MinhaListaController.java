package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.ListaItemAtualizacaoRequest;
import app.lista.restaurantes.dto.ListaItemRequest;
import app.lista.restaurantes.dto.ListaItemResponse;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.FotoAvaliacaoService;
import app.lista.restaurantes.service.ListaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * A lista do usuário logado. Não há id de usuário na URL: ele sempre vem do token,
 * então não tem como alguém mexer na lista de outra pessoa trocando um número.
 */
@RestController
@RequestMapping("/me/lista")
@RequiredArgsConstructor
public class MinhaListaController {

    private final ListaService service;
    private final FotoAvaliacaoService fotoService;

    // GET /me/lista?status=JA_FUI&tipo=PIZZA  (os dois filtros são opcionais)
    @GetMapping
    public List<ListaItemResponse> listar(@AuthenticationPrincipal Jwt jwt,
                                          @RequestParam(required = false) StatusLista status,
                                          @RequestParam(required = false) TipoComida tipo) {
        return service.listar(UsuarioLogado.id(jwt), status, tipo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ListaItemResponse adicionar(@AuthenticationPrincipal Jwt jwt,
                                       @Valid @RequestBody ListaItemRequest dados) {
        return service.adicionar(UsuarioLogado.id(jwt), dados);
    }

    @PutMapping("/{id}")
    public ListaItemResponse atualizar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                       @Valid @RequestBody ListaItemAtualizacaoRequest dados) {
        return service.atualizar(UsuarioLogado.id(jwt), id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.remover(UsuarioLogado.id(jwt), id);
    }

    // ---------- Fotos da avaliação ----------

    // POST /me/lista/7/fotos  (multipart/form-data, uma ou mais partes "fotos")  ->  todas as fotos do item
    @PostMapping(value = "/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<String> enviarFotos(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                    @RequestPart("fotos") List<MultipartFile> fotos) {
        return fotoService.adicionar(UsuarioLogado.id(jwt), id, fotos);
    }

    @DeleteMapping("/{id}/fotos/{fotoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerFoto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long fotoId) {
        fotoService.remover(UsuarioLogado.id(jwt), id, fotoId);
    }
}
