package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.dto.ListaItemRequest;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.Localizacao;
import web.restaurante.dto.SugestaoRestaurante;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.TipoComida;
import web.restaurante.sessao.Sessao;

import java.util.List;
import java.util.Map;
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
        var itens = api.minhaLista(status, tipo);
        model.addAttribute("itens", itens);
        // Lista vazia de verdade (não só pelo filtro): a tela mostra o convite para o Explorar
        boolean semFiltro = status == null && tipo == null;
        model.addAttribute("listaVazia", itens.isEmpty() && (semFiltro || api.minhaLista(null, null).isEmpty()));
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
     * O usuário digita o nome do estabelecimento; mostramos os restaurantes do app parecidos,
     * ignorando maiúsculas e acentos e tolerando erros de digitação ("bolsole" acha "Boussolé").
     * Enquanto ele digita, o app.js pede /lista/adicionar/sugestoes e troca a lista sem recarregar;
     * esta página completa serve para o Enter, o F5 e para quem está sem JavaScript.
     * Usuário comum não cadastra restaurante: só escolhe um que já existe.
     */
    @GetMapping("/lista/adicionar")
    public String adicionar(@RequestParam(required = false) String nome, Model model) {
        String busca = nome == null ? "" : nome.trim();
        model.addAttribute("nome", busca);
        if (nome == null) {
            return "lista-adicionar"; // só abriu a tela
        }
        String erro = conferirBusca(busca);
        if (erro != null) {
            model.addAttribute("erro", erro);
            return "lista-adicionar";
        }
        model.addAttribute("resultados", opcoes(busca, MAXIMO_RESULTADOS));
        return "lista-adicionar";
    }

    /**
     * GET /lista/adicionar/sugestoes?q=bouss  ->  JSON com as opções, para a lista que aparece
     * enquanto a pessoa digita. Texto curto demais: lista vazia (não é erro, ela ainda está digitando).
     */
    @GetMapping("/lista/adicionar/sugestoes")
    @ResponseBody
    public List<Opcao> sugestoes(@RequestParam(defaultValue = "") String q) {
        String busca = q.trim();
        return conferirBusca(busca) == null ? opcoes(busca, 10) : List.of();
    }

    private static String conferirBusca(String busca) {
        if (busca.length() < 2) {
            return "Digite pelo menos 2 letras do nome";
        }
        return busca.length() > 100 ? "Nome longo demais" : null;
    }

    /** Os restaurantes parecidos com o nome, já com o meu status (se estão na minha lista). */
    private List<Opcao> opcoes(String busca, int limite) {
        Localizacao local = sessao.getLocalizacao();
        Map<Long, StatusLista> meus = api.minhaLista(null, null).stream()
                .collect(Collectors.toMap(i -> i.restaurante().id(), ListaItemResponse::status, (a, b) -> a));
        return api.sugestoes(busca, local, limite).stream()
                .map(r -> Opcao.de(r, meus.get(r.id()), local))
                .toList();
    }

    /**
     * Uma opção da busca, no formato que a página (Thymeleaf) e o app.js (JSON) usam.
     * perto: dentro do raio do usuário (10 km).
     */
    public record Opcao(Long id, String nome, String endereco, TipoComida tipoComida, String tipoRotulo,
                        Double distanciaKm, boolean perto, StatusLista status, String statusRotulo) {

        static Opcao de(SugestaoRestaurante r, StatusLista status, Localizacao local) {
            boolean perto = local != null && r.distanciaKm() != null && r.distanciaKm() <= local.raioKm();
            return new Opcao(r.id(), r.nome(), r.endereco(), r.tipoComida(), r.tipoComida().getRotulo(),
                    r.distanciaKm(), perto, status, status == null ? null : status.getRotulo());
        }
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
