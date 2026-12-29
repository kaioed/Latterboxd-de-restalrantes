package web.restaurante.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.dto.TokenResponse;
import web.restaurante.form.CadastroForm;
import web.restaurante.form.LoginForm;
import web.restaurante.sessao.Sessao;

/** Entrar, criar conta e sair. O token devolvido pela API fica guardado na Sessao. */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private final ApiClient api;
    private final Sessao sessao;

    @GetMapping("/entrar")
    public String entrar(@RequestParam(required = false) String voltar, Model model) {
        if (sessao.isLogado()) {
            return "redirect:/"; // já entrou: vai direto para o app
        }
        model.addAttribute("form", new LoginForm());
        model.addAttribute("voltar", voltar);
        return "entrar";
    }

    @PostMapping("/entrar")
    public String entrar(@Valid @ModelAttribute("form") LoginForm form, BindingResult erros,
                         @RequestParam(required = false) String voltar, Model model,
                         HttpServletRequest request, RedirectAttributes redirect) {
        // Campo vazio ou e-mail inválido: mostra o erro sem chamar a API
        if (erros.hasErrors()) {
            model.addAttribute("voltar", voltar);
            return "entrar";
        }
        try {
            return logar(api.login(form), voltar, request, redirect);
        } catch (ApiException e) {
            // 401 aqui é e-mail ou senha errados: mostra no formulário
            if (!e.isErroDoFormulario() && e.getStatus() != 401) {
                throw e;
            }
            ErrosApi.copiar(e, erros);
            model.addAttribute("voltar", voltar);
            return "entrar";
        }
    }

    @GetMapping("/cadastrar")
    public String cadastrar(Model model) {
        if (sessao.isLogado()) {
            return "redirect:/";
        }
        model.addAttribute("form", new CadastroForm());
        return "cadastrar";
    }

    @PostMapping("/cadastrar")
    public String cadastrar(@Valid @ModelAttribute("form") CadastroForm form, BindingResult erros,
                            HttpServletRequest request, RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return "cadastrar";
        }
        try {
            return logar(api.registrar(form), null, request, redirect);
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) {
                throw e;
            }
            ErrosApi.copiar(e, erros);
            return "cadastrar";
        }
    }

    @PostMapping("/sair")
    public String sair(HttpServletRequest request) {
        sessao.sair();
        HttpSession sessaoHttp = request.getSession(false);
        if (sessaoHttp != null) {
            sessaoHttp.invalidate();
        }
        return "redirect:/entrar";
    }

    private String logar(TokenResponse resposta, String voltar, HttpServletRequest request,
                         RedirectAttributes redirect) {
        // Troca o id da sessão no login (evita "session fixation": alguém que conhecia
        // o id antigo não herda o login)
        request.getSession(true);
        request.changeSessionId();
        sessao.entrar(resposta);
        redirect.addFlashAttribute("aviso", "Olá, " + resposta.usuario().nome() + "!");
        String destino = paginaInicial(sessao, destinoSeguro(voltar));
        if (resposta.localizacao() == null) {
            // Ainda não sabemos onde a pessoa está: pergunta antes de abrir o app
            return "redirect:" + UriComponentsBuilder.fromPath("/localizacao")
                    .queryParam("depois", destino).encode().toUriString();
        }
        return "redirect:" + destino;
    }

    /**
     * "/" vira direto a tela inicial (Minha lista; para o admin, o Explorar). Assim não passamos
     * por um redirect a mais, que gastaria o aviso "Olá, ..." antes de ele aparecer.
     */
    static String paginaInicial(Sessao sessao, String destino) {
        if (!"/".equals(destino)) return destino;
        return sessao.isAdmin() ? "/explorar" : "/lista";
    }

    /** Só aceita voltar para uma página deste site (nunca para "//outro-site.com"). */
    static String destinoSeguro(String voltar) {
        if (voltar != null && voltar.startsWith("/") && !voltar.startsWith("//") && !voltar.startsWith("/\\")) {
            return voltar;
        }
        return "/";
    }
}
