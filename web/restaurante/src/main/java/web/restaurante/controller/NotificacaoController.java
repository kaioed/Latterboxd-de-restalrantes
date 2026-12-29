package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import web.restaurante.dto.NotificacaoResponse;
import web.restaurante.dto.PaginaResponse;
import web.restaurante.client.ApiClient;

import java.util.Map;

/** A página de notificações e o número do sininho do topo. */
@Controller
@RequiredArgsConstructor
public class NotificacaoController {

    private static final int POR_PAGINA = 20;

    private final ApiClient api;

    /**
     * Abrir a página marca tudo como lido. A lista é buscada ANTES de marcar,
     * para as novas ainda aparecerem destacadas desta vez.
     */
    @GetMapping("/notificacoes")
    public String notificacoes(@RequestParam(defaultValue = "0") int pagina, Model model) {
        PaginaResponse<NotificacaoResponse> lista = api.notificacoes(Math.max(pagina, 0), POR_PAGINA);
        if (lista.itens().stream().anyMatch(n -> !n.lida())) {
            api.marcarNotificacoesComoLidas();
        }
        model.addAttribute("pagina", lista);
        return "notificacoes";
    }

    /** GET /notificacoes/contagem  ->  {"total": 3}. O app.js pergunta ao abrir a página e de minuto em minuto. */
    @GetMapping("/notificacoes/contagem")
    public ResponseEntity<Map<String, Long>> contagem() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("total", api.notificacoesNaoLidas()));
    }
}
