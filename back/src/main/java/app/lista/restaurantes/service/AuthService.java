package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.LocalizacaoResponse;
import app.lista.restaurantes.dto.LoginRequest;
import app.lista.restaurantes.dto.RegistroRequest;
import app.lista.restaurantes.dto.TokenResponse;
import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.ConflitoException;
import app.lista.restaurantes.exception.CredenciaisInvalidasException;
import app.lista.restaurantes.repository.UsuarioRepository;
import app.lista.restaurantes.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Value("${app.localizacao.raio-km:20}")
    private int raioKm;

    @Transactional
    public TokenResponse registrar(RegistroRequest dados) {
        String email = normalizarEmail(dados.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflitoException("Já existe uma conta com este e-mail");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(dados.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(dados.senha()));
        usuarioRepository.save(usuario);

        // Já devolve o token: a pessoa entra logada logo após se cadastrar
        return gerarResposta(usuario);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest dados) {
        // A mesma mensagem para "e-mail não existe" e "senha errada":
        // assim ninguém descobre quais e-mails têm conta.
        Usuario usuario = usuarioRepository.findByEmail(normalizarEmail(dados.email()))
                .orElseThrow(CredenciaisInvalidasException::new);

        if (!passwordEncoder.matches(dados.senha(), usuario.getSenhaHash())) {
            throw new CredenciaisInvalidasException();
        }
        return gerarResposta(usuario);
    }

    private TokenResponse gerarResposta(Usuario usuario) {
        TokenService.TokenGerado token = tokenService.gerar(usuario);
        return new TokenResponse(token.valor(), "Bearer", token.expiraEm(),
                UsuarioResumo.de(usuario), usuario.getPapel(), LocalizacaoResponse.de(usuario, raioKm, false));
    }

    /** "Kaio@Email.com " e "kaio@email.com" são a mesma conta. */
    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
