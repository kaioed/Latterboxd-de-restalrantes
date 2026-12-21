package app.lista.restaurantes.admin;

import app.lista.restaurantes.entity.Papel;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Roda uma vez, logo depois que a API sobe. Garante que exista exatamente um
 * administrador: o do .env. Se você trocar a senha no .env e reiniciar a API,
 * a senha do admin muda junto. Ninguém vira admin pelo site.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminProperties.class)
public class AdminInicial implements ApplicationRunner {

    private static final int SENHA_MINIMA = 12;

    private final AdminProperties props;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.configurado()) {
            log.warn("ADMIN_EMAIL/ADMIN_SENHA não definidos no .env: a API vai subir sem administrador.");
            return;
        }
        if (props.senha().length() < SENHA_MINIMA) {
            throw new IllegalStateException("ADMIN_SENHA precisa ter pelo menos " + SENHA_MINIMA + " caracteres");
        }

        String email = props.email().trim().toLowerCase(Locale.ROOT);
        Usuario admin = usuarios.findByEmail(email).orElseGet(Usuario::new);
        boolean novo = admin.getId() == null;

        admin.setEmail(email);
        admin.setNome(props.nome() == null || props.nome().isBlank() ? "Administrador" : props.nome().trim());
        admin.setPapel(Papel.ADMIN);
        // Só gera um hash novo se a senha do .env mudou (o BCrypt é lento de propósito)
        if (novo || !passwordEncoder.matches(props.senha(), admin.getSenhaHash())) {
            admin.setSenhaHash(passwordEncoder.encode(props.senha()));
        }
        usuarios.save(admin);

        int rebaixados = usuarios.rebaixarOutrosAdmins(email, Papel.ADMIN, Papel.USUARIO);
        log.info("Administrador {} ({}).{}", novo ? "criado" : "conferido", email,
                rebaixados > 0 ? " " + rebaixados + " admin(s) antigo(s) voltaram a ser usuário." : "");
    }
}
