package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.EsqueciSenhaRequest;
import app.lista.restaurantes.dto.LoginRequest;
import app.lista.restaurantes.dto.RedefinirSenhaRequest;
import app.lista.restaurantes.dto.RegistroRequest;
import app.lista.restaurantes.dto.TokenResponse;
import app.lista.restaurantes.service.AuthService;
import app.lista.restaurantes.service.SenhaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;
    private final SenhaService senhaService;

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse registrar(@Valid @RequestBody RegistroRequest dados) {
        return service.registrar(dados);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest dados) {
        return service.login(dados);
    }

    // Sempre 204, exista o e-mail ou não (veja SenhaService.solicitar)
    @PostMapping("/esqueci-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest dados) {
        senhaService.solicitar(dados);
    }

    @PostMapping("/redefinir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest dados) {
        senhaService.redefinir(dados);
    }
}
