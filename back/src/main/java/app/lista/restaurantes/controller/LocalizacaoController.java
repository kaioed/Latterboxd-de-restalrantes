package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.CidadeRequest;
import app.lista.restaurantes.dto.LocalizacaoRequest;
import app.lista.restaurantes.dto.LocalizacaoResponse;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.LocalizacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Onde eu estou. As coordenadas são arredondadas (~1 km) antes de gravar. */
@RestController
@RequestMapping("/me/localizacao")
@RequiredArgsConstructor
public class LocalizacaoController {

    private final LocalizacaoService service;

    // PUT /me/localizacao  {"latitude": -23.27, "longitude": -51.27}
    @PutMapping
    public LocalizacaoResponse porCoordenadas(@Valid @RequestBody LocalizacaoRequest dados,
                                              @AuthenticationPrincipal Jwt jwt) {
        return service.porCoordenadas(UsuarioLogado.id(jwt), dados);
    }

    // PUT /me/localizacao/cidade  {"cidade": "Cambé", "uf": "PR"}
    @PutMapping("/cidade")
    public LocalizacaoResponse porCidade(@Valid @RequestBody CidadeRequest dados, @AuthenticationPrincipal Jwt jwt) {
        return service.porCidade(UsuarioLogado.id(jwt), dados);
    }
}
