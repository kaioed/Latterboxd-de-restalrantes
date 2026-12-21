package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.TipoComida;

/** Minha lista (precisa de login, veja WebConfig). */
@Controller
@RequiredArgsConstructor
public class ListaController {

    private final ApiClient api;

    // GET /lista?status=JA_FUI&tipo=PIZZA
    @GetMapping("/lista")
    public String minhaLista(@RequestParam(required = false) StatusLista status,
                             @RequestParam(required = false) TipoComida tipo, Model model) {
        model.addAttribute("itens", api.minhaLista(status, tipo));
        model.addAttribute("status", status);
        model.addAttribute("tipo", tipo);
        return "lista";
    }

    @PostMapping("/lista/{itemId}/remover")
    public String remover(@PathVariable Long itemId, @RequestParam Long restauranteId, RedirectAttributes redirect) {
        api.removerItem(itemId);
        redirect.addFlashAttribute("aviso", "Removido da sua lista");
        return "redirect:/restaurantes/" + restauranteId;
    }
}
