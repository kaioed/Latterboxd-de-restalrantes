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
 * Explorar: o mapa em tela cheia com os restaurantes. A lista fica numa gaveta que abre
 * pelo botão "Lista de restaurantes" em cima do mapa. A busca por nome e os filtros rodam no
 * navegador (app.js), sem recarregar a página: aqui só mandamos os restaurantes uma vez.
 */
@Controller
@RequiredArgsConstructor
public class ExplorarController {

    private final ApiClient api;
    private final Sessao sessao;

    /**
     * Página inicial: a lista pessoal do usuário. O admin não tem lista própria,
     * então vai direto para o Explorar. (Sem login, o LoginInterceptor já mandou para /entrar.)
     */
    @GetMapping("/")
    public String inicio() {
        return sessao.isAdmin() ? "redirect:/explorar" : "redirect:/lista";
    }

    // GET /explorar                 perto de mim (ou todos, se a pessoa não informou onde está)
    // GET /explorar?alcance=todos   todos os restaurantes do app
    // GET /explorar?lista=1         só os da minha lista
    @GetMapping("/explorar")
    public String explorar(@RequestParam(required = false) String alcance,
                           @RequestParam(required = false) String lista, Model model) {
        Localizacao local = sessao.getLocalizacao();
        boolean temLista = sessao.isLogado() && !sessao.isAdmin();
        boolean soMinhaLista = temLista && lista != null;
        boolean perto = !soMinhaLista && local != null && !"todos".equals(alcance);

        List<ListaItemResponse> minhaLista = temLista ? api.minhaLista(null, null) : List.of();
        Map<Long, ListaItemResponse> meus = minhaLista.stream()
                .collect(Collectors.toMap(i -> i.restaurante().id(), i -> i, (a, b) -> a));

        // Cada pino: o restaurante + o meu item (status/nota), se eu tiver
        List<Ponto> pontos;
        if (soMinhaLista) {
            pontos = minhaLista.stream().map(i -> new Ponto(i.restaurante(), i)).toList();
        } else {
            List<RestauranteResponse> restaurantes = perto ? api.listarPerto(null, null, local)
                    : api.listarRestaurantes(null, null);
            pontos = restaurantes.stream().map(r -> new Ponto(r, meus.get(r.id()))).toList();
        }
        model.addAttribute("pontos", pontos);
        model.addAttribute("perto", perto);
        model.addAttribute("soMinhaLista", soMinhaLista);
        model.addAttribute("temLista", temLista);
        // O mapa abre sempre na região do usuário; o círculo do raio só aparece em "Perto de mim"
        model.addAttribute("centro", local);
        return "explorar";
    }

    /** Endereço antigo do mapa: /mapa (minha lista), /mapa?todos (perto), /mapa?todos&alcance=todos. */
    @GetMapping("/mapa")
    public String mapaAntigo(@RequestParam(required = false) String todos,
                             @RequestParam(required = false) String alcance) {
        if (todos == null) {
            return "redirect:/explorar?lista=1";
        }
        return "todos".equals(alcance) ? "redirect:/explorar?alcance=todos" : "redirect:/explorar";
    }

    /** Um pino: restaurante e, se estiver na minha lista, o item (status, nota). */
    public record Ponto(RestauranteResponse restaurante, ListaItemResponse item) {

        public StatusLista status() {
            return item == null ? null : item.status();
        }
    }
}
