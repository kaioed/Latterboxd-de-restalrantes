package app.lista.restaurantes.exception;

/** Algo já existe e não pode ser duplicado (ex.: e-mail já cadastrado). Vira HTTP 409. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
