package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.LocalizacaoResponse;
import app.lista.restaurantes.dto.LoginRequest;
import app.lista.restaurantes.dto.RegistroRequest;
import app.lista.restaurantes.dto.TokenResponse;
import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.ConflitoException;
import app.lista.restaurantes.exception.CredenciaisInvalidasException;
import app.lista.restaurantes.exception.MuitasTentativasException;
import app.lista.restaurantes.repository.UsuarioRepository;
import app.lista.restaurantes.security.LimiteTentativas;
import app.lista.restaurantes.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final LimiteTentativas limite;

    /**
     * Hash de uma senha qualquer, só para gastar o mesmo tempo quando o e-mail não existe.
     * Sem isso, "e-mail sem conta" responderia bem mais rápido que "senha errada" (o BCrypt
     * é lento), e dava para descobrir quais e-mails têm conta medindo o tempo da resposta.
     */
    private volatile String hashFalso;

    @Value("${app.localizacao.raio-km:10}")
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
        String email = normalizarEmail(dados.email());
        long minutos = limite.minutosBloqueado(email);
        if (minutos > 0) {
            throw new MuitasTentativasException(minutos);
        }
        // A mesma mensagem (e o mesmo tempo) para "e-mail não existe" e "senha errada":
        // assim ninguém descobre quais e-mails têm conta.
        Optional<Usuario> encontrado = usuarioRepository.findByEmail(email);
        String hash = encontrado.map(Usuario::getSenhaHash).orElseGet(this::hashFalso);
        boolean senhaCerta = passwordEncoder.matches(dados.senha(), hash);
        if (encontrado.isEmpty() || !senhaCerta) {
            limite.registrarErro(email);
            throw new CredenciaisInvalidasException();
        }
        limite.limpar(email);
        return gerarResposta(encontrado.get());
    }

    private String hashFalso() {
        if (hashFalso == null) {
            hashFalso = passwordEncoder.encode("senha-que-ninguem-usa");
        }
        return hashFalso;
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
