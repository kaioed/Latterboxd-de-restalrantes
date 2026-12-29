package web.restaurante.sessao;

import lombok.Getter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;
import web.restaurante.dto.Localizacao;
import web.restaurante.dto.TokenResponse;
import web.restaurante.dto.UsuarioResumo;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * Quem está logado. @SessionScope: o Spring cria um objeto destes para cada navegador
 * (cada sessão), então cada usuário tem o seu token. O token nunca vai para o navegador:
 * ele fica aqui no servidor e o navegador só recebe o cookie da sessão.
 */
@Component
@SessionScope
public class Sessao implements Serializable {

    /**
     * Fixo de propósito: sem ele o Java calcula um número a partir dos métodos da classe, e
     * qualquer método novo impedia de ler as sessões gravadas em disco (todo mundo deslogado).
     * O valor é o que a classe tinha antes de ele ser fixado, para as sessões atuais continuarem valendo.
     */
    @Serial
    private static final long serialVersionUID = -8022441074625359759L;

    private String token;
    private Instant expiraEm;
    @Getter
    private UsuarioResumo usuario;
    private String papel;
    private Localizacao localizacao;

    public void entrar(TokenResponse resposta) {
        this.token = resposta.token();
        this.expiraEm = resposta.expiraEm();
        this.usuario = resposta.usuario();
        this.papel = resposta.papel();
        this.localizacao = resposta.localizacao();
    }

    /** Depois de trocar a foto: o menu do topo passa a mostrar a nova. */
    public void atualizarUsuario(UsuarioResumo usuario) {
        if (this.usuario != null && usuario != null && this.usuario.id().equals(usuario.id())) {
            this.usuario = usuario;
        }
    }

    /** Depois que a pessoa informa onde está. */
    public void setLocalizacao(Localizacao localizacao) {
        this.localizacao = localizacao;
    }

    /** Onde estou, ou null se ainda não informei. Usado nas telas: ${@sessao.localizacao} */
    public Localizacao getLocalizacao() {
        return isLogado() ? localizacao : null;
    }

    public void sair() {
        token = null;
        expiraEm = null;
        usuario = null;
        papel = null;
        localizacao = null;
    }

    /** Logado e com o token ainda dentro da validade. */
    public boolean isLogado() {
        return token != null && (expiraEm == null || expiraEm.isAfter(Instant.now()));
    }

    /** Token para mandar à API, ou null se não estiver logado. */
    public String getToken() {
        return isLogado() ? token : null;
    }

    /** Usado no menu e nas telas: ${@sessao.usuarioLogado} */
    public UsuarioResumo getUsuarioLogado() {
        return isLogado() ? usuario : null;
    }

    /**
     * É o administrador? Serve só para mostrar ou esconder botões e o menu Admin:
     * quem realmente barra quem não é admin é a API, olhando o token.
     */
    public boolean isAdmin() {
        return isLogado() && "ADMIN".equals(papel);
    }

    public Long getUsuarioId() {
        return isLogado() ? usuario.id() : null;
    }
}
