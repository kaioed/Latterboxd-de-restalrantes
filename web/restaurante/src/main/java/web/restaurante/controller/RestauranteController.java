package web.restaurante.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.RestauranteResponse;
import web.restaurante.form.AvaliacaoForm;
import web.restaurante.form.RestauranteForm;
import web.restaurante.sessao.Sessao;

/**
 * Detalhe, cadastro e edição de restaurante, e o formulário "Minha lista" do detalhe.
 * Formulários HTML só enviam GET e POST, por isso editar é POST /restaurantes/{id}/editar
 * (este controller é que chama o PUT na API).
 * Depois de um POST que deu certo, redirecionamos (padrão Post/Redirect/Get): assim
 * apertar F5 não reenvia o formulário.
 */
@Controller
@RequestMapping("/restaurantes")
@RequiredArgsConstructor
public class RestauranteController {

    private final ApiClient api;
    private final Sessao sessao;

    // ---------- Detalhe ----------

    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean editar, Model model) {
        ListaItemResponse item = meuItem(id);
        model.addAttribute("avaliacao", AvaliacaoForm.de(item));
        montarDetalhe(model, api.buscarRestaurante(id), item, editar || item == null);
        return "restaurante";
    }

    @PostMapping("/{id}/lista")
    public String salvarNaLista(@PathVariable Long id,
                                @Valid @ModelAttribute("avaliacao") AvaliacaoForm form, BindingResult erros,
                                Model model, RedirectAttributes redirect) {
        if (form.faltaNota()) {
            erros.rejectValue("nota", "obrigatoria", "Dê uma nota de 1 a 5 para \"Já fui\"");
        }
        if (!erros.hasErrors()) {
            try {
                if (form.getItemId() != null) {
                    api.atualizarItem(form.getItemId(), form.paraAtualizacao());
                } else {
                    api.adicionarNaLista(form.paraInclusao(id));
                }
                redirect.addFlashAttribute("aviso", "Salvo na sua lista!");
                return "redirect:/restaurantes/" + id;
            } catch (ApiException e) {
                if (!e.isErroDoFormulario()) {
                    throw e;
                }
                ErrosApi.copiar(e, erros);
            }
        }
        // Deu erro: mostra a mesma página com o formulário e as mensagens
        montarDetalhe(model, api.buscarRestaurante(id), meuItem(id), true);
        return "restaurante";
    }

    private void montarDetalhe(Model model, RestauranteResponse r, ListaItemResponse item, boolean mostrarFormulario) {
        Long eu = sessao.getUsuarioId();
        // Mesma regra do back: só quem cadastrou edita (ou qualquer um logado, se não tem dono).
        // O admin edita qualquer um.
        // Importados do OpenStreetMap: só o admin.
        boolean podeEditar = sessao.isAdmin() || eu != null && !r.isImportado()
                && (r.criadoPor() == null || r.criadoPor().id().equals(eu));
        model.addAttribute("r", r);
        model.addAttribute("item", item);
        model.addAttribute("podeEditar", podeEditar);
        model.addAttribute("mostrarFormulario", mostrarFormulario);
    }

    /** O item da minha lista para este restaurante, ou null. */
    private ListaItemResponse meuItem(Long restauranteId) {
        if (!sessao.isLogado()) {
            return null;
        }
        return api.minhaLista(null, null).stream()
                .filter(i -> i.restaurante().id().equals(restauranteId))
                .findFirst().orElse(null);
    }

    // ---------- Cadastrar ----------

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("form", new RestauranteForm());
        return "restaurante-form";
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") RestauranteForm form, BindingResult erros,
                        RedirectAttributes redirect) {
        if (erros.hasErrors()) {
            return "restaurante-form";
        }
        try {
            RestauranteResponse salvo = api.criarRestaurante(form);
            redirect.addFlashAttribute("aviso", "Restaurante cadastrado!");
            return "redirect:/restaurantes/" + salvo.id();
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) {
                throw e;
            }
            ErrosApi.copiar(e, erros);
            return "restaurante-form";
        }
    }

    // ---------- Editar ----------

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("form", RestauranteForm.de(api.buscarRestaurante(id)));
        model.addAttribute("id", id);
        return "restaurante-form";
    }

    @PostMapping("/{id}/editar")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") RestauranteForm form,
                            BindingResult erros, Model model, RedirectAttributes redirect) {
        model.addAttribute("id", id);
        if (erros.hasErrors()) {
            return "restaurante-form";
        }
        try {
            api.atualizarRestaurante(id, form);
            redirect.addFlashAttribute("aviso", "Restaurante atualizado!");
            return "redirect:/restaurantes/" + id;
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) {
                throw e; // ex.: 403 "Só quem cadastrou o restaurante pode editá-lo"
            }
            ErrosApi.copiar(e, erros);
            return "restaurante-form";
        }
    }
}
