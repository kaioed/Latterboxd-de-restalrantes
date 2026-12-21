package web.restaurante.controller;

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
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.form.RedefinirSenhaForm;

import java.util.regex.Pattern;

/**
 * "Esqueci minha senha" (pede o link por e-mail) e "Redefinir senha" (a página do link).
 * As duas são públicas: quem esqueceu a senha não está logado.
 */
@Controller
@RequiredArgsConstructor
public class SenhaController {

    /** Onde guardamos o token do link enquanto a pessoa digita a nova senha. */
    private static final String TOKEN = "tokenRedefinicao";

    /** Mesma regra dos outros formulários: algo@algo.algo, sem espaços. */
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final ApiClient api;

    // ---------- Pedir o link ----------

    @GetMapping("/esqueci-senha")
    public String esqueci() {
        return "esqueci-senha";
    }

    @PostMapping("/esqueci-senha")
    public String esqueci(@RequestParam(required = false) String email, Model model) {
        if (email == null || email.isBlank()) {
            model.addAttribute("erro", "Digite o e-mail da sua conta");
            return "esqueci-senha";
        }
        if (!EMAIL.matcher(email).matches() || email.length() > 254) {
            model.addAttribute("erro", "E-mail inválido");
            model.addAttribute("email", email);
            return "esqueci-senha";
        }
        try {
            api.esqueciSenha(email);
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) {
                throw e;
            }
            model.addAttribute("erro", e.getCampos().getOrDefault("email", e.getMessage()));
            model.addAttribute("email", email);
            return "esqueci-senha";
        }
        // Mesma mensagem exista a conta ou não (não revelamos quem tem conta)
        model.addAttribute("enviado", true);
        model.addAttribute("email", email);
        return "esqueci-senha";
    }

    // ---------- Página do link do e-mail ----------

    /**
     * O link chega como /redefinir-senha?token=...  Guardamos o token na sessão e
     * redirecionamos para a mesma página SEM o token na URL: assim ele não fica no
     * histórico do navegador nem vaza para outros sites (cabeçalho Referer).
     */
    @GetMapping(value = "/redefinir-senha", params = "token")
    public String abrirLink(@RequestParam String token, HttpSession sessao) {
        sessao.setAttribute(TOKEN, token);
        return "redirect:/redefinir-senha";
    }

    @GetMapping("/redefinir-senha")
    public String redefinir(HttpSession sessao, Model model, RedirectAttributes redirect) {
        if (sessao.getAttribute(TOKEN) == null) {
            redirect.addFlashAttribute("aviso", "Abra o link que enviamos para o seu e-mail.");
            return "redirect:/esqueci-senha";
        }
        model.addAttribute("form", new RedefinirSenhaForm());
        return "redefinir-senha";
    }

    @PostMapping("/redefinir-senha")
    public String redefinir(@Valid @ModelAttribute("form") RedefinirSenhaForm form, BindingResult erros,
                            HttpSession sessao, RedirectAttributes redirect) {
        String token = (String) sessao.getAttribute(TOKEN);
        if (token == null) {
            return "redirect:/esqueci-senha";
        }
        if (form.getConfirmacao() != null && !form.getConfirmacao().equals(form.getNovaSenha())) {
            erros.rejectValue("confirmacao", "diferente", "As senhas não são iguais");
        }
        if (erros.hasErrors()) {
            return "redefinir-senha"; // vazio, curta ou diferente: nem chama a API
        }
        try {
            api.redefinirSenha(token, form.getNovaSenha());
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) {
                throw e;
            }
            ErrosApi.copiar(e, erros); // senha curta, ou link vencido/já usado
            return "redefinir-senha";
        }
        sessao.removeAttribute(TOKEN);
        redirect.addFlashAttribute("aviso", "Senha alterada! Entre com a nova senha.");
        return "redirect:/entrar";
    }
}
