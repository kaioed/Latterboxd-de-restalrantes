package app.lista.restaurantes.exception;

/** O usuário está logado, mas não pode mexer nesse recurso. Vira HTTP 403. */
public class AcessoNegadoException extends RuntimeException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
