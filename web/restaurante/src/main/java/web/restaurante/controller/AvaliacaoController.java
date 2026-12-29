package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.dto.InteracaoResponse;

/**
 * Curtidas e comentários nas avaliações.
 * O app.js manda estes pedidos sem recarregar a página, com o cabeçalho "X-Parcial: 1": a resposta
 * é só o pedaço que muda (JSON nas curtidas, o HTML da conversa nos comentários). Sem JavaScript,
 * os mesmos formulários funcionam do jeito normal: salvam e voltam para a página de onde vieram.
 */
@Controller
@RequiredArgsConstructor
public class AvaliacaoController {

    private final ApiClient api;

    /** A página de uma avaliação: o cartão e a conversa toda, já aberta. */
    @GetMapping("/avaliacoes/{id}")
    public String ver(@PathVariable Long id, Model model) {
        try {
            model.addAttribute("f", api.avaliacao(id));
        } catch (ApiException e) {
            if (e.getStatus() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            throw e;
        }
        montarConversa(model, id, null);
        return "avaliacao";
    }

    // ---------- Curtir ----------

    /** curtir=true curte, false descurte. Com JavaScript: devolve os números novos em JSON. */
    @PostMapping(value = "/avaliacoes/{id}/curtir", headers = "X-Parcial=1")
    @ResponseBody
    public InteracaoResponse curtirParcial(@PathVariable Long id, @RequestParam boolean curtir) {
        return api.curtir(id, curtir);
    }

    @PostMapping("/avaliacoes/{id}/curtir")
    public String curtir(@PathVariable Long id, @RequestParam boolean curtir,
                         @RequestParam(required = false) String depois) {
        api.curtir(id, curtir);
        return "redirect:" + AuthController.destinoSeguro(depois);
    }

    // ---------- Comentários ----------

    /** O HTML da conversa, para o app.js abrir embaixo do cartão. */
    @GetMapping(value = "/avaliacoes/{id}/comentarios", headers = "X-Parcial=1")
    public String conversa(@PathVariable Long id, Model model) {
        montarConversa(model, id, null);
        return "fragmentos :: conversa";
    }

    @PostMapping(value = "/avaliacoes/{id}/comentarios", headers = "X-Parcial=1")
    public String comentarParcial(@PathVariable Long id, @RequestParam(required = false) String texto, Model model) {
        montarConversa(model, id, comentar(id, texto));
        return "fragmentos :: conversa";
    }

    @PostMapping("/avaliacoes/{id}/comentarios")
    public String comentar(@PathVariable Long id, @RequestParam(required = false) String texto,
                           RedirectAttributes redirect) {
        String erro = comentar(id, texto);
        redirect.addFlashAttribute("aviso", erro != null ? erro : "Comentário publicado!");
        return "redirect:/avaliacoes/" + id + "#comentarios";
    }

    @PostMapping(value = "/avaliacoes/{id}/comentarios/{comentarioId}/apagar", headers = "X-Parcial=1")
    public String apagarParcial(@PathVariable Long id, @PathVariable Long comentarioId, Model model) {
        api.apagarComentario(id, comentarioId);
        montarConversa(model, id, null);
        return "fragmentos :: conversa";
    }

    @PostMapping("/avaliacoes/{id}/comentarios/{comentarioId}/apagar")
    public String apagar(@PathVariable Long id, @PathVariable Long comentarioId, RedirectAttributes redirect) {
        api.apagarComentario(id, comentarioId);
        redirect.addFlashAttribute("aviso", "Comentário apagado");
        return "redirect:/avaliacoes/" + id + "#comentarios";
    }

    /**
     * Publica o comentário. Devolve a mensagem de erro (texto vazio, longo demais), ou null se deu certo.
     * texto chega null quando está em branco: o WebAdvice transforma texto só de espaços em null.
     */
    private String comentar(Long id, String texto) {
        String limpo = texto == null ? "" : texto.strip();
        if (limpo.isEmpty()) {
            return "Escreva o comentário";
        }
        if (limpo.length() > 500) {
            return "O comentário pode ter no máximo 500 caracteres";
        }
        try {
            api.comentar(id, limpo);
            return null;
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) {
                throw e;
            }
            return e.getMessage();
        }
    }

    private void montarConversa(Model model, Long id, String erro) {
        model.addAttribute("itemId", id);
        model.addAttribute("comentarios", api.comentarios(id));
        model.addAttribute("erroComentario", erro);
    }
}
