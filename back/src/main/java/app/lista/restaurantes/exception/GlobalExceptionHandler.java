package app.lista.restaurantes.exception;

import app.lista.restaurantes.dto.ErroResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Captura as exceções lançadas por qualquer controller e as transforma
 * em respostas JSON no formato ErroResponse.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> naoEncontrado(RecursoNaoEncontradoException ex, HttpServletRequest req) {
        return resposta(HttpStatus.NOT_FOUND, ex.getMessage(), req, null);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponse> regraNegocio(RegraNegocioException ex, HttpServletRequest req) {
        return resposta(HttpStatus.BAD_REQUEST, ex.getMessage(), req, null);
    }

    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ErroResponse> conflito(ConflitoException ex, HttpServletRequest req) {
        return resposta(HttpStatus.CONFLICT, ex.getMessage(), req, null);
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroResponse> credenciais(CredenciaisInvalidasException ex, HttpServletRequest req) {
        return resposta(HttpStatus.UNAUTHORIZED, ex.getMessage(), req, null);
    }

    @ExceptionHandler(MuitasTentativasException.class)
    public ResponseEntity<ErroResponse> muitasTentativas(MuitasTentativasException ex, HttpServletRequest req) {
        return resposta(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), req, null);
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<ErroResponse> acessoNegado(AcessoNegadoException ex, HttpServletRequest req) {
        return resposta(HttpStatus.FORBIDDEN, ex.getMessage(), req, null);
    }

    /** Sem token, token expirado ou adulterado. Chega aqui pelo JsonAuthErrorHandler. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErroResponse> naoAutenticado(AuthenticationException ex, HttpServletRequest req) {
        return resposta(HttpStatus.UNAUTHORIZED, "Faça login para acessar este recurso", req, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResponse> semPermissao(AccessDeniedException ex, HttpServletRequest req) {
        return resposta(HttpStatus.FORBIDDEN, "Você não tem permissão para isso", req, null);
    }

    /**
     * O banco recusou a gravação por uma regra dele (UNIQUE, FK, CHECK).
     * Ex.: duas requisições quase simultâneas adicionando o mesmo restaurante:
     * as duas passam pela checagem do service, mas o UNIQUE barra a segunda.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> integridade(DataIntegrityViolationException ex, HttpServletRequest req) {
        log.warn("Violação de integridade em {}: {}", req.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return resposta(HttpStatus.CONFLICT, "A operação conflita com dados já existentes", req, null);
    }

    /** Falhas do Bean Validation (@NotBlank, @Size...) no corpo da requisição. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError erro : ex.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(erro.getField(), erro.getDefaultMessage());
        }
        return resposta(HttpStatus.BAD_REQUEST, "Um ou mais campos estão inválidos", req, campos);
    }

    /** JSON malformado ou valor que não existe no enum (ex.: tipoComida "SUSHII"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> corpoIlegivel(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return resposta(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido ou com valor desconhecido", req, null);
    }

    /** Parâmetro da URL com tipo errado (ex.: /restaurantes/abc ou ?tipo=XYZ). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> tipoErrado(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        String msg = "Valor inválido para o parâmetro '" + ex.getName() + "'";
        return resposta(HttpStatus.BAD_REQUEST, msg, req, null);
    }

    /** Faltou um parâmetro obrigatório na URL (ex.: /usuarios sem ?busca=). */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResponse> parametroFaltando(MissingServletRequestParameterException ex,
                                                         HttpServletRequest req) {
        String msg = "Parâmetro obrigatório ausente: '" + ex.getParameterName() + "'";
        return resposta(HttpStatus.BAD_REQUEST, msg, req, null);
    }

    /** Arquivo maior que spring.servlet.multipart.max-file-size (foto de perfil). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErroResponse> arquivoGrande(MaxUploadSizeExceededException ex, HttpServletRequest req) {
        return resposta(HttpStatus.CONTENT_TOO_LARGE, "Arquivo grande demais. Envie uma foto de até 5 MB", req, null);
    }

    /** Qualquer erro não previsto: registra no log e não expõe detalhes ao cliente. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> inesperado(Exception ex, HttpServletRequest req) {
        // Erros do próprio Spring MVC (rota inexistente = 404, método errado = 405, ...)
        // já sabem o status certo; não são falhas do servidor.
        if (ex instanceof ErrorResponse erroSpring) {
            HttpStatusCode codigo = erroSpring.getStatusCode();
            HttpStatus status = HttpStatus.resolve(codigo.value());
            String msg = status == HttpStatus.NOT_FOUND ? "Rota não encontrada"
                    : status == HttpStatus.METHOD_NOT_ALLOWED ? "Método HTTP não permitido nesta rota"
                    : "Requisição inválida";
            return resposta(status != null ? status : HttpStatus.BAD_REQUEST, msg, req, null);
        }
        log.error("Erro inesperado em {}", req.getRequestURI(), ex);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor", req, null);
    }

    private ResponseEntity<ErroResponse> resposta(HttpStatus status, String mensagem,
                                                  HttpServletRequest req, Map<String, String> campos) {
        ErroResponse corpo = new ErroResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), mensagem, req.getRequestURI(), campos);
        return ResponseEntity.status(status).body(corpo);
    }
}
