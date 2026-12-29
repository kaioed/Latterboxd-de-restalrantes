package web.restaurante.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import web.restaurante.client.ApiClient;
import web.restaurante.dto.AmigoResponse;
import web.restaurante.dto.PerfilResponse;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.TipoComida;
import web.restaurante.sessao.Sessao;

import java.util.List;

/** Amigos (todas as pessoas do app), perfil e lista de cada uma, seguir e deixar de seguir. */
@Controller
@RequiredArgsConstructor
public class UsuarioController {

    private final ApiClient api;
    private final Sessao sessao;

    /**
     * GET /usuarios  ->  página "Amigos": todas as pessoas do app, quem eu sigo primeiro.
     * Enquanto o app tem poucas pessoas, mostramos todo mundo; a busca da página só filtra
     * essa lista no navegador (app.js). ?busca=ana já abre com o filtro preenchido.
     */
    @GetMapping("/usuarios")
    public String amigos(@RequestParam(required = false) String busca, Model model) {
        model.addAttribute("busca", busca != null && busca.length() <= 80 ? busca : null);
        List<AmigoResponse> todos = api.todosUsuarios();
        model.addAttribute("sigo", todos.stream().filter(AmigoResponse::euSigo).toList());
        model.addAttribute("outros", todos.stream().filter(a -> !a.euSigo()).toList());
        return "usuarios";
    }

    // GET /usuarios/5?status=JA_FUI&tipo=PIZZA
    @GetMapping("/usuarios/{id}")
    public String perfil(@PathVariable Long id,
                         @RequestParam(required = false) StatusLista status,
                         @RequestParam(required = false) TipoComida tipo, Model model) {
        PerfilResponse p = api.perfil(id);
        model.addAttribute("p", p);
        model.addAttribute("souEu", p.id().equals(sessao.getUsuarioId()));
        model.addAttribute("itens", api.listaDoUsuario(id, status, tipo));
        model.addAttribute("status", status);
        model.addAttribute("tipo", tipo);
        return "perfil";
    }

    // "depois": para onde voltar (ex.: a página Amigos); sem ele, volta ao perfil da pessoa
    @PostMapping("/usuarios/{id}/seguir")
    public String seguir(@PathVariable Long id, @RequestParam(required = false) String depois) {
        api.seguir(id);
        return "redirect:" + voltarPara(depois, id);
    }

    @PostMapping("/usuarios/{id}/deixar-de-seguir")
    public String deixarDeSeguir(@PathVariable Long id, @RequestParam(required = false) String depois) {
        api.deixarDeSeguir(id);
        return "redirect:" + voltarPara(depois, id);
    }

    private static String voltarPara(String depois, Long id) {
        return depois == null ? "/usuarios/" + id : AuthController.destinoSeguro(depois);
    }
}
