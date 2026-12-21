package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;

/** Painel do administrador. O AdminInterceptor (WebConfig) só deixa o admin chegar aqui. */
@Controller
@RequiredArgsConstructor
public class AdminController {

    private final ApiClient api;

    @GetMapping("/admin")
    public String painel(Model model) {
        model.addAttribute("usuarios", api.adminUsuarios());
        model.addAttribute("restaurantes", api.listarRestaurantes(null, null));
        model.addAttribute("zonas", api.adminZonas());
        return "admin";
    }

    @PostMapping("/admin/zonas/{id}/importar")
    public String importarZona(@PathVariable Long id, RedirectAttributes redirect) {
        api.adminImportarZona(id);
        redirect.addFlashAttribute("aviso", "Importação iniciada. Recarregue a página em alguns instantes.");
        return "redirect:/admin";
    }

    @PostMapping("/admin/usuarios/{id}/excluir")
    public String excluirUsuario(@PathVariable Long id, RedirectAttributes redirect) {
        api.adminExcluirUsuario(id);
        redirect.addFlashAttribute("aviso", "Conta excluída");
        return "redirect:/admin";
    }

    /** Botão "Excluir" da página do restaurante e da tabela do painel. */
    @PostMapping("/restaurantes/{id}/excluir")
    public String excluirRestaurante(@PathVariable Long id, RedirectAttributes redirect) {
        api.excluirRestaurante(id);
        redirect.addFlashAttribute("aviso", "Restaurante excluído");
        return "redirect:/admin";
    }
}
