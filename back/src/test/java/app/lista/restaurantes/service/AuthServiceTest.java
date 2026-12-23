package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.LoginRequest;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.CredenciaisInvalidasException;
import app.lista.restaurantes.exception.MuitasTentativasException;
import app.lista.restaurantes.repository.UsuarioRepository;
import app.lista.restaurantes.security.LimiteTentativas;
import app.lista.restaurantes.security.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final TokenService tokens = mock(TokenService.class);
    private final LimiteTentativas limite = new LimiteTentativas();
    private final AuthService service = new AuthService(usuarios, encoder, tokens, limite);

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNome("Ana");
        u.setEmail("ana@exemplo.com");
        u.setSenhaHash("hash-da-ana");
        return u;
    }

    @Test
    void emailSemContaTambemPassaPeloBcrypt() {
        // Mesmo tempo de resposta que "senha errada": não revela quem tem conta
        when(usuarios.findByEmail("ninguem@exemplo.com")).thenReturn(Optional.empty());
        when(encoder.encode(anyString())).thenReturn("hash-falso");

        assertThatThrownBy(() -> service.login(new LoginRequest("ninguem@exemplo.com", "x")))
                .isInstanceOf(CredenciaisInvalidasException.class);
        verify(encoder).matches("x", "hash-falso");
    }

    @Test
    void bloqueiaDepoisDeMuitasSenhasErradas() {
        when(usuarios.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(usuario()));
        when(encoder.matches(eq("errada"), anyString())).thenReturn(false);

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.login(new LoginRequest(" Ana@Exemplo.com ", "errada")))
                    .isInstanceOf(CredenciaisInvalidasException.class);
        }
        // A 6ª nem confere a senha: já responde 429, mesmo que a senha esteja certa
        assertThatThrownBy(() -> service.login(new LoginRequest("ana@exemplo.com", "certa")))
                .isInstanceOf(MuitasTentativasException.class);
        verify(encoder, never()).matches(eq("certa"), anyString());
    }

    @Test
    void senhaCertaEntra() {
        Usuario ana = usuario();
        when(usuarios.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(ana));
        when(encoder.matches("certa", "hash-da-ana")).thenReturn(true);
        when(tokens.gerar(ana)).thenReturn(new TokenService.TokenGerado("tok", Instant.now()));

        assertThat(service.login(new LoginRequest("ana@exemplo.com", "certa")).token()).isEqualTo("tok");
    }
}
