package app.lista.restaurantes.admin;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Lê o bloco "app.admin" do application.yml, que por sua vez lê ADMIN_EMAIL,
 * ADMIN_SENHA e ADMIN_NOME do arquivo .env (que não vai para o git).
 */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String email, String senha, String nome) {

    public boolean configurado() {
        return email != null && !email.isBlank() && senha != null && !senha.isBlank();
    }
}
