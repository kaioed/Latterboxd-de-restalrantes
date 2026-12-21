package app.lista.restaurantes.exception;

/** Lançada quando o pedido é válido no formato, mas quebra uma regra do app. Vira HTTP 400. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
