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
import web.restaurante.dto.PerfilResponse;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.TipoComida;
import web.restaurante.sessao.Sessao;

/** Buscar pessoas, ver perfil e lista delas, seguir e deixar de seguir. */
@Controller
@RequiredArgsConstructor
public class UsuarioController {

    private final ApiClient api;
    private final Sessao sessao;

    // GET /usuarios?busca=ana
    @GetMapping("/usuarios")
    public String buscar(@RequestParam(required = false) String busca, Model model) {
        model.addAttribute("busca", busca);
        // A API exige pelo menos 2 letras; com menos, mostramos o erro e nem chamamos
        if (busca != null && busca.length() < 2) {
            model.addAttribute("erro", "Digite pelo menos 2 letras do nome");
        } else if (busca != null && busca.length() > 80) {
            model.addAttribute("erro", "Busca muito longa (máximo 80 letras)");
        } else if (busca != null) {
            model.addAttribute("pessoas", api.buscarUsuarios(busca));
        }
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

    @PostMapping("/usuarios/{id}/seguir")
    public String seguir(@PathVariable Long id) {
        api.seguir(id);
        return "redirect:/usuarios/" + id;
    }

    @PostMapping("/usuarios/{id}/deixar-de-seguir")
    public String deixarDeSeguir(@PathVariable Long id) {
        api.deixarDeSeguir(id);
        return "redirect:/usuarios/" + id;
    }
}
