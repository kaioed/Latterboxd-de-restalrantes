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
import web.restaurante.client.ApiException;
import web.restaurante.dto.ListaItemRequest;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.Localizacao;
import web.restaurante.dto.RestauranteResponse;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.TipoComida;
import web.restaurante.sessao.Sessao;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Minha lista (precisa de login, veja WebConfig). */
@Controller
@RequiredArgsConstructor
public class ListaController {

    private final ApiClient api;
    private final Sessao sessao;

    /** No máximo quantos resultados mostrar na busca do "Adicionar". */
    private static final int MAXIMO_RESULTADOS = 30;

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

    // ---------- Adicionar restaurante à minha lista ----------

    /**
     * GET /lista/adicionar?nome=bella
     * O usuário digita o nome do estabelecimento; mostramos os restaurantes do app com esse nome,
     * primeiro os perto dele (do mais perto ao mais longe), depois os de outros lugares.
     * Usuário comum não cadastra restaurante: só escolhe um que já existe.
     */
    @GetMapping("/lista/adicionar")
    public String adicionar(@RequestParam(required = false) String nome, Model model) {
        String busca = nome == null ? "" : nome.trim();
        model.addAttribute("nome", busca);
        if (nome == null) {
            return "lista-adicionar"; // só abriu a tela
        }
        if (busca.length() < 2) {
            model.addAttribute("erro", "Digite pelo menos 2 letras do nome");
            return "lista-adicionar";
        }
        if (busca.length() > 100) {
            model.addAttribute("erro", "Nome longo demais");
            return "lista-adicionar";
        }

        List<RestauranteResponse> resultados = new ArrayList<>();
        Localizacao local = sessao.getLocalizacao();
        if (local != null) {
            resultados.addAll(api.listarPerto(null, busca, local));
        }
        int perto = resultados.size();
        Set<Long> jaListados = resultados.stream().map(RestauranteResponse::id).collect(Collectors.toCollection(HashSet::new));
        api.listarRestaurantes(null, busca).stream()
                .filter(r -> jaListados.add(r.id()))
                .forEach(resultados::add);

        // O que já está na minha lista aparece marcado, em vez dos botões
        Map<Long, StatusLista> meus = api.minhaLista(null, null).stream()
                .collect(Collectors.toMap(i -> i.restaurante().id(), ListaItemResponse::status, (a, b) -> a));

        model.addAttribute("resultados", resultados.stream().limit(MAXIMO_RESULTADOS).toList());
        model.addAttribute("total", resultados.size());
        model.addAttribute("perto", Math.min(perto, MAXIMO_RESULTADOS));
        model.addAttribute("meusStatus", meus);
        return "lista-adicionar";
    }

    /** Botão "Quero ir" da busca: adiciona direto. ("Já fui" vai para a página do restaurante, para dar a nota.) */
    @PostMapping("/lista/adicionar")
    public String adicionarQueroIr(@RequestParam Long restauranteId, @RequestParam(required = false) String nome,
                                   RedirectAttributes redirect) {
        try {
            api.adicionarNaLista(new ListaItemRequest(restauranteId, StatusLista.QUERO_IR, null, null, null));
            redirect.addFlashAttribute("aviso", "Adicionado à sua lista como \"Quero ir\"!");
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) {
                throw e;
            }
            redirect.addFlashAttribute("aviso", e.getMessage()); // ex.: já está na sua lista
        }
        redirect.addAttribute("nome", nome == null ? "" : nome);
        return "redirect:/lista/adicionar";
    }
}
