package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import web.restaurante.client.ApiClient;

/** O que as pessoas que eu sigo marcaram, 20 por página. */
@Controller
@RequiredArgsConstructor
public class FeedController {

    private static final int TAMANHO = 20;

    private final ApiClient api;

    @GetMapping("/feed")
    public String feed(@RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("pagina", api.feed(Math.max(pagina, 0), TAMANHO));
        return "feed";
    }
}
