package web.restaurante.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.restaurante.client.ApiException;
import web.restaurante.config.Csrf;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.TipoComida;
import web.restaurante.sessao.Sessao;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Vale para todos os controllers: dados comuns das páginas e tratamento de erros. */
@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class WebAdvice {

    private final Sessao sessao;

    @Value("${api.url}")
    private String apiUrl;

    /** Tira espaços das pontas e transforma campo vazio em null (ex.: Instagram em branco). */
    @InitBinder
    public void configurarFormularios(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // Disponíveis em todas as páginas: ${tipos}, ${statusLista}, ${caminho}
    @ModelAttribute("tipos")
    public TipoComida[] tipos() {
        return TipoComida.values();
    }

    @ModelAttribute("statusLista")
    public StatusLista[] statusLista() {
        return StatusLista.values();
    }

    /** Token CSRF para os pedidos feitos pelo JavaScript (vai num <meta> do head). */
    @ModelAttribute("csrfToken")
    public String csrfToken(HttpServletRequest request) {
        return Csrf.token(request);
    }

    @ModelAttribute("caminho")
    public String caminho(HttpServletRequest request) {
        return request.getRequestURI();
    }

    /** Erro que a API devolveu e o controller não tratou. */
    @ExceptionHandler(ApiException.class)
    public ModelAndView erroDaApi(ApiException e) {
        if (e.getStatus() == 401) {
            // Token vencido ou inválido: desloga e pede login de novo
            sessao.sair();
            return new ModelAndView("redirect:/entrar?expirou");
        }
        HttpStatus status = HttpStatus.resolve(e.getStatus());
        return paginaDeErro(status != null ? status : HttpStatus.BAD_GATEWAY, e.getMessage());
    }

    /**
     * Arquivo maior que spring.servlet.multipart.max-file-size. Acontece antes de chegar ao
     * controller (o Spring lê o arquivo primeiro), por isso é tratado aqui.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String arquivoGrande(HttpServletRequest request, RedirectAttributes redirect) {
        // Fotos da avaliação (POST /restaurantes/5/lista): volta para a página do restaurante
        Matcher avaliacao = AVALIACAO.matcher(request.getRequestURI());
        if (avaliacao.matches()) {
            redirect.addFlashAttribute("aviso", "Fotos grandes demais. Cada uma pode ter até 5 MB.");
            return "redirect:/restaurantes/" + avaliacao.group(1);
        }
        redirect.addFlashAttribute("aviso", "Foto grande demais. Escolha uma de até 5 MB.");
        return sessao.isLogado() ? "redirect:/usuarios/" + sessao.getUsuarioId() : "redirect:/";
    }

    private static final Pattern AVALIACAO = Pattern.compile("/restaurantes/(\\d+)/lista");

    /** Não conseguiu nem conectar na API (back-end desligado?). */
    @ExceptionHandler(ResourceAccessException.class)
    public ModelAndView apiForaDoAr(ResourceAccessException e) {
        log.warn("API inacessível em {}: {}", apiUrl, e.getMessage());
        return paginaDeErro(HttpStatus.SERVICE_UNAVAILABLE,
                "Não consegui falar com a API em " + apiUrl + ". O back-end está rodando?");
    }

    private ModelAndView paginaDeErro(HttpStatus status, String mensagem) {
        ModelAndView mv = new ModelAndView("error");
        mv.setStatus(status);
        mv.addObject("status", status.value());
        mv.addObject("mensagem", mensagem);
        return mv;
    }
}
