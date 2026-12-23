package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import web.restaurante.client.ApiClient;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.Localizacao;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.TipoComida;
import web.restaurante.sessao.Sessao;

import java.util.Map;
import java.util.stream.Collectors;

/** Página inicial: todos os restaurantes no mapa e na lista, com busca e filtro de tipo. */
@Controller
@RequiredArgsConstructor
public class ExplorarController {

    private final ApiClient api;
    private final Sessao sessao;

    // GET /?tipo=PIZZA&busca=forno            (perto de mim, se eu informei onde estou)
    // GET /?alcance=todos                     (todos os restaurantes do app)
    @GetMapping("/")
    public String explorar(@RequestParam(required = false) TipoComida tipo,
                           @RequestParam(required = false) String busca,
                           @RequestParam(required = false) String alcance,
                           Model model) {
        // O campo tem maxlength=100, mas a URL pode ser editada à mão: corta em vez de dar erro na API
        if (busca != null && busca.length() > 100) {
            busca = busca.substring(0, 100);
        }
        Localizacao local = sessao.getLocalizacao();
        boolean perto = local != null && !"todos".equals(alcance);
        model.addAttribute("restaurantes", perto ? api.listarPerto(tipo, busca, local) : api.listarRestaurantes(tipo, busca));
        model.addAttribute("perto", perto);
        model.addAttribute("tipo", tipo);
        model.addAttribute("busca", busca);

        // Logado: id do restaurante -> "Já fui"/"Quero ir", para colorir os pinos e cartões
        Map<Long, StatusLista> meusStatus = Map.of();
        if (sessao.isLogado()) {
            meusStatus = api.minhaLista(null, null).stream()
                    .collect(Collectors.toMap(i -> i.restaurante().id(), ListaItemResponse::status, (a, b) -> a));
        }
        model.addAttribute("meusStatus", meusStatus);
        return "explorar";
    }
}
