package web.restaurante.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.PesquisaRestaurante;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.RestauranteResponse;
import web.restaurante.form.AvaliacaoForm;
import web.restaurante.form.RestauranteForm;
import web.restaurante.sessao.Sessao;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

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

    /** Quantas avaliações de outras pessoas por página, no fim da página do restaurante. */
    private static final int AVALIACOES_POR_PAGINA = 10;

    // ?status=JA_FUI: vem da tela "Adicionar à minha lista", já deixa "Já fui" marcado no formulário
    // ?pagina=1: a página das avaliações das outras pessoas (0 é a primeira)
    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean editar,
                          @RequestParam(required = false) StatusLista status,
                          @RequestParam(defaultValue = "0") int pagina, Model model) {
        ListaItemResponse item = meuItem(id);
        AvaliacaoForm avaliacao = AvaliacaoForm.de(item);
        if (item == null && status != null) {
            avaliacao.setStatus(status);
        }
        model.addAttribute("avaliacao", avaliacao);
        montarDetalhe(model, api.buscarRestaurante(id), item, editar || item == null, pagina);
        return "restaurante";
    }

    /**
     * Salva a avaliação e depois as fotos (o formulário é multipart/form-data):
     * fotos: as novas, já reduzidas pelo app.js; removerFotos: ids das que a pessoa marcou para tirar.
     */
    @PostMapping("/{id}/lista")
    public String salvarNaLista(@PathVariable Long id,
                                @Valid @ModelAttribute("avaliacao") AvaliacaoForm form, BindingResult erros,
                                @RequestParam(required = false) List<MultipartFile> fotos,
                                @RequestParam(required = false) List<Long> removerFotos,
                                Model model, RedirectAttributes redirect) {
        if (form.faltaNota()) {
            erros.rejectValue("nota", "obrigatoria", "Dê uma nota de 1 a 5 para \"Já fui\"");
        }
        if (!erros.hasErrors()) {
            try {
                Long itemId = form.getItemId();
                if (itemId != null) {
                    api.atualizarItem(itemId, form.paraAtualizacao());
                } else {
                    itemId = api.adicionarNaLista(form.paraInclusao(id)).id();
                }
                // "Quero ir" não tem fotos (a API já apagou as que existiam)
                String avisoFotos = form.getStatus() == StatusLista.JA_FUI
                        ? salvarFotos(itemId, fotos, removerFotos) : null;
                redirect.addFlashAttribute("aviso", avisoFotos != null ? avisoFotos : "Salvo na sua lista!");
                return "redirect:/restaurantes/" + id;
            } catch (ApiException e) {
                if (!e.isErroDoFormulario()) {
                    throw e;
                }
                ErrosApi.copiar(e, erros);
            }
        }
        // Deu erro: mostra a mesma página com o formulário e as mensagens
        montarDetalhe(model, api.buscarRestaurante(id), meuItem(id), true, 0);
        return "restaurante";
    }

    /**
     * Tira as fotos marcadas e envia as novas. A avaliação já foi salva: se as fotos derem erro
     * (não é imagem, passou de 4...), devolve o aviso para mostrar, em vez de perder o resto.
     */
    private String salvarFotos(Long itemId, List<MultipartFile> fotos, List<Long> removerFotos) {
        try {
            if (removerFotos != null) {
                removerFotos.forEach(fotoId -> api.removerFotoAvaliacao(itemId, fotoId));
            }
            List<byte[]> novas = new ArrayList<>();
            for (MultipartFile foto : fotos == null ? List.<MultipartFile>of() : fotos) {
                if (!foto.isEmpty()) {
                    novas.add(foto.getBytes());
                }
            }
            if (!novas.isEmpty()) {
                api.enviarFotosAvaliacao(itemId, novas);
            }
            return null;
        } catch (ApiException e) {
            // 400: não era imagem / passou do limite; 404: foto já removida; 413: grande demais
            if (!e.isErroDoFormulario() && e.getStatus() != 404 && e.getStatus() != 413) {
                throw e;
            }
            return "Avaliação salva, mas as fotos não: " + e.getMessage();
        } catch (IOException e) {
            return "Avaliação salva, mas não deu para ler as fotos. Tente de novo.";
        }
    }

    private void montarDetalhe(Model model, RestauranteResponse r, ListaItemResponse item, boolean mostrarFormulario,
                               int pagina) {
        model.addAttribute("r", r);
        model.addAttribute("avaliacoes", api.avaliacoesDoRestaurante(r.id(), Math.max(pagina, 0), AVALIACOES_POR_PAGINA));
        // A minha avaliação com as curtidas e comentários que ela recebeu ("Quero ir" não tem)
        model.addAttribute("minhaAvaliacao", item != null && item.status() == StatusLista.JA_FUI
                ? api.avaliacao(item.id()) : null);
        model.addAttribute("item", item);
        model.addAttribute("podeEditar", podeEditar(r));
        model.addAttribute("mostrarFormulario", mostrarFormulario);
    }

    /**
     * Mesma regra da API (RestauranteService.atualizar): o admin edita qualquer um; um usuário
     * comum só o que ele mesmo cadastrou. Importados do OpenStreetMap e sem autor: só o admin.
     */
    private boolean podeEditar(RestauranteResponse r) {
        Long eu = sessao.getUsuarioId();
        return sessao.isAdmin()
                || eu != null && !r.isImportado() && r.criadoPor() != null && r.criadoPor().id().equals(eu);
    }

    /** Quem não pode editar recebe 404, como nas páginas do admin (não contamos que a tela existe). */
    private RestauranteResponse paraEditar(Long id) {
        RestauranteResponse r = api.buscarRestaurante(id);
        if (!podeEditar(r)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return r;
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

    // ---------- Cadastrar (só o admin: veja WebConfig) ----------

    /**
     * Passo 1: o admin digita nome e endereço e clica em "Pesquisar" (GET com ?nome=&endereco=).
     * Passo 2: a API procura o resto no OpenStreetMap e o formulário completo aparece preenchido,
     * para ele conferir e salvar. Com ?manual=true, o formulário aparece vazio (sem pesquisar).
     */
    @GetMapping("/novo")
    public String novo(@RequestParam(required = false) String nome,
                       @RequestParam(required = false) String endereco,
                       @RequestParam(defaultValue = "false") boolean manual, Model model) {
        RestauranteForm form = new RestauranteForm();
        boolean pesquisou = nome != null || endereco != null;
        model.addAttribute("pNome", nome);
        model.addAttribute("pEndereco", endereco);
        if (pesquisou) {
            String n = nome == null ? "" : nome.trim();
            String e = endereco == null ? "" : endereco.trim();
            form.setNome(n);
            form.setEndereco(e);
            // Mesma regra do formulário no navegador: sem nome ou endereço, nem chama a API
            if (n.isEmpty() || e.isEmpty() || n.length() > 120 || e.length() > 255) {
                model.addAttribute("erroPesquisa", n.isEmpty() || e.isEmpty()
                        ? "Digite o nome e o endereço para pesquisar" : "Nome ou endereço longo demais");
            } else {
                try {
                    PesquisaRestaurante p = api.pesquisarRestaurante(n, e);
                    form = RestauranteForm.de(p);
                    model.addAttribute("pesquisa", p);
                } catch (ApiException ex) {
                    if (!ex.isErroDoFormulario()) {
                        throw ex;
                    }
                    // Ex.: endereço não encontrado. O formulário aparece para preencher à mão.
                    model.addAttribute("erroPesquisa", ex.getMessage());
                }
            }
        }
        model.addAttribute("form", form);
        model.addAttribute("mostrarCampos", pesquisou || manual);
        return "restaurante-form";
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") RestauranteForm form, BindingResult erros,
                        Model model, RedirectAttributes redirect) {
        model.addAttribute("mostrarCampos", true);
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
        model.addAttribute("form", RestauranteForm.de(paraEditar(id)));
        model.addAttribute("id", id);
        model.addAttribute("mostrarCampos", true);
        return "restaurante-form";
    }

    @PostMapping("/{id}/editar")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") RestauranteForm form,
                            BindingResult erros, Model model, RedirectAttributes redirect) {
        paraEditar(id);
        model.addAttribute("id", id);
        model.addAttribute("mostrarCampos", true);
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
