package web.restaurante.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiClient;
import web.restaurante.client.ApiException;
import web.restaurante.client.CidadesIbge;
import web.restaurante.dto.Localizacao;
import web.restaurante.sessao.Sessao;

import java.time.Duration;
import java.util.List;

/**
 * "Onde você está?". Aparece logo depois do primeiro login e pelo menu (nome da cidade).
 * Duas formas: o botão "Usar minha localização" (o navegador pergunta se pode) ou
 * digitar cidade + estado. A API guarda só a região (~1 km), nunca o ponto exato.
 */
@Controller
@RequiredArgsConstructor
public class LocalizacaoController {

    public static final List<String> UFS = List.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA",
            "MT", "MS", "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");

    private final ApiClient api;
    private final Sessao sessao;
    private final CidadesIbge cidades;

    @GetMapping("/localizacao")
    public String pagina(@RequestParam(required = false) String depois, Model model) {
        model.addAttribute("depois", AuthController.destinoSeguro(depois));
        model.addAttribute("ufs", UFS);
        return "localizacao";
    }

    /**
     * GET /localizacao/cidades?uf=PR -> ["Abatiá", "Adrianópolis", ...]. O app.js pede a lista ao
     * escolher o estado e filtra no navegador enquanto a pessoa digita a cidade. O navegador pode
     * guardar a resposta por um dia (a lista de municípios quase nunca muda).
     */
    @GetMapping(value = "/localizacao/cidades", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> cidades(@RequestParam(required = false) String uf) {
        if (uf == null || !UFS.contains(uf)) {
            return ResponseEntity.badRequest().body(List.of());
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate())
                .body(cidades.doEstado(uf));
    }

    @PostMapping("/localizacao/coordenadas")
    public String porCoordenadas(@RequestParam(required = false) Double latitude,
                                 @RequestParam(required = false) Double longitude,
                                 @RequestParam(required = false) String depois,
                                 Model model, RedirectAttributes redirect) {
        if (latitude == null || longitude == null || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
            return erro("Não recebi sua localização. Tente de novo ou digite a cidade.", depois, null, null, model);
        }
        try {
            return pronto(api.definirLocalizacao(latitude, longitude), depois, redirect);
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) throw e;
            return erro(e.getMessage(), depois, null, null, model);
        }
    }

    @PostMapping("/localizacao/cidade")
    public String porCidade(@RequestParam(required = false) String cidade,
                            @RequestParam(required = false) String uf,
                            @RequestParam(required = false) String depois,
                            Model model, RedirectAttributes redirect) {
        if (cidade == null || cidade.isBlank()) {
            return erro("Digite o nome da cidade.", depois, cidade, uf, model);
        }
        if (cidade.length() > 100) {
            return erro("Nome de cidade muito longo.", depois, cidade, uf, model);
        }
        if (uf == null || !UFS.contains(uf)) {
            return erro("Escolha o estado (UF).", depois, cidade, uf, model);
        }
        try {
            return pronto(api.definirCidade(cidade, uf), depois, redirect);
        } catch (ApiException e) {
            if (!e.isErroDoFormulario()) throw e;
            return erro(e.getMessage(), depois, cidade, uf, model);
        }
    }

    private String pronto(Localizacao local, String depois, RedirectAttributes redirect) {
        sessao.setLocalizacao(local);
        redirect.addFlashAttribute("aviso", local.importando()
                ? "Você está em " + local.cidade() + ". Estamos buscando restaurantes da sua região: eles aparecem em alguns minutos."
                : "Você está em " + local.cidade() + ".");
        return "redirect:" + AuthController.paginaInicial(sessao, AuthController.destinoSeguro(depois));
    }

    private String erro(String mensagem, String depois, String cidade, String uf, Model model) {
        model.addAttribute("erro", mensagem);
        model.addAttribute("cidade", cidade);
        model.addAttribute("uf", uf);
        model.addAttribute("depois", AuthController.destinoSeguro(depois));
        model.addAttribute("ufs", UFS);
        return "localizacao";
    }
}
