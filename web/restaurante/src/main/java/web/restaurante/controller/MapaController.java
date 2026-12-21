package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import web.restaurante.client.ApiClient;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.Localizacao;
import web.restaurante.dto.RestauranteResponse;
import web.restaurante.dto.StatusLista;
import web.restaurante.sessao.Sessao;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Página do mapa em tela cheia. Por padrão mostra a minha lista; com ?todos mostra
 * todos os restaurantes. A busca por nome e os filtros rodam no navegador (app.js),
 * sem recarregar a página: aqui só mandamos os restaurantes uma vez.
 */
@Controller
@RequiredArgsConstructor
public class MapaController {

    private final ApiClient api;
    private final Sessao sessao;

    // GET /mapa   (minha lista)      GET /mapa?todos   (restaurantes perto de mim)
    // GET /mapa?todos&alcance=todos  (todos os restaurantes do app)
    @GetMapping("/mapa")
    public String mapa(@RequestParam(required = false) String todos,
                       @RequestParam(required = false) String alcance, Model model) {
        // Sem login não há "minha lista": mostra todos
        boolean mostrarTodos = todos != null || !sessao.isLogado();

        List<ListaItemResponse> minhaLista = sessao.isLogado() ? api.minhaLista(null, null) : List.of();
        Map<Long, ListaItemResponse> meus = minhaLista.stream()
                .collect(Collectors.toMap(i -> i.restaurante().id(), i -> i, (a, b) -> a));

        // Cada ponto do mapa: o restaurante + o meu item (status/nota), se eu tiver
        Localizacao local = sessao.getLocalizacao();
        boolean perto = mostrarTodos && local != null && !"todos".equals(alcance);
        List<RestauranteResponse> restaurantes = !mostrarTodos ? List.of()
                : perto ? api.listarPerto(null, null, local) : api.listarRestaurantes(null, null);
        List<Ponto> pontos = mostrarTodos
                ? restaurantes.stream().map(r -> new Ponto(r, meus.get(r.id()))).toList()
                : minhaLista.stream().map(i -> new Ponto(i.restaurante(), i)).toList();
        model.addAttribute("perto", perto);
        // Onde o mapa abre: sempre na região do usuário (sua cidade e o raio em volta), em qualquer aba.
        // O círculo do raio só é desenhado na aba "Perto de mim".
        model.addAttribute("centro", local);

        model.addAttribute("pontos", pontos);
        model.addAttribute("mostrarTodos", mostrarTodos);
        return "mapa";
    }

    /** Um pino: restaurante e, se estiver na minha lista, o item (status, nota). */
    public record Ponto(RestauranteResponse restaurante, ListaItemResponse item) {

        public StatusLista status() {
            return item == null ? null : item.status();
        }
    }
}
