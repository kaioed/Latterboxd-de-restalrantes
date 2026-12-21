package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.EsqueciSenhaRequest;
import app.lista.restaurantes.dto.RedefinirSenhaRequest;
import app.lista.restaurantes.entity.RedefinicaoSenha;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.RedefinicaoSenhaRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

/** "Esqueci minha senha": gera o link, manda por e-mail e troca a senha quando a pessoa volta. */
@Slf4j
@Service
@RequiredArgsConstructor
public class SenhaService {

    private static final Duration VALIDADE = Duration.ofMinutes(30);
    private static final Duration INTERVALO_MINIMO = Duration.ofMinutes(1);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarios;
    private final RedefinicaoSenhaRepository redefinicoes;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    /** Endereço do site (front-end), onde fica a página de trocar a senha. */
    @Value("${app.front-url}")
    private String frontUrl;

    /**
     * Não avisa se o e-mail existe ou não: a resposta é sempre a mesma.
     * Assim ninguém usa esta tela para descobrir quem tem conta.
     */
    @Transactional
    public void solicitar(EsqueciSenhaRequest dados) {
        String email = dados.email().trim().toLowerCase(Locale.ROOT);
        Optional<Usuario> encontrado = usuarios.findByEmail(email);
        if (encontrado.isEmpty()) {
            log.info("Pedido de troca de senha para e-mail sem conta");
            return;
        }
        Usuario usuario = encontrado.get();
        Instant agora = Instant.now();
        if (redefinicoes.existsByUsuarioIdAndCriadoEmAfter(usuario.getId(), agora.minus(INTERVALO_MINIMO))) {
            return; // acabou de pedir: não manda outro e-mail
        }
        redefinicoes.anularAbertos(usuario.getId(), agora);

        // 32 bytes aleatórios = impossível de adivinhar. Vai no link; no banco, só o hash.
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RedefinicaoSenha r = new RedefinicaoSenha();
        r.setUsuario(usuario);
        r.setTokenHash(hash(token));
        r.setExpiraEm(agora.plus(VALIDADE));
        redefinicoes.save(r);

        String link = UriComponentsBuilder.fromUriString(frontUrl)
                .path("/redefinir-senha").queryParam("token", token).toUriString();
        emailService.enviarRedefinicaoSenha(usuario.getEmail(), usuario.getNome(), link, VALIDADE.toMinutes());
    }

    @Transactional
    public void redefinir(RedefinirSenhaRequest dados) {
        RedefinicaoSenha r = redefinicoes.findByTokenHash(hash(dados.token()))
                .filter(RedefinicaoSenha::isValido)
                .orElseThrow(() -> new RegraNegocioException(
                        "Este link é inválido ou expirou. Peça um novo em \"Esqueci minha senha\"."));

        Usuario usuario = r.getUsuario();
        usuario.setSenhaHash(passwordEncoder.encode(dados.novaSenha()));
        // Marca este (e qualquer outro aberto) como usado: o link não funciona de novo
        redefinicoes.anularAbertos(usuario.getId(), Instant.now());
        log.info("Senha trocada pelo link de redefinição (usuário {})", usuario.getId());
    }

    private static String hash(String token) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // todo Java tem SHA-256
        }
    }
}
