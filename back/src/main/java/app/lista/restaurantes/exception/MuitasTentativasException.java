package app.lista.restaurantes.exception;

/** Errou a senha vezes demais em pouco tempo. Vira HTTP 429 (Too Many Requests). */
public class MuitasTentativasException extends RuntimeException {

    public MuitasTentativasException(long minutos) {
        super("Muitas tentativas de login erradas. Espere " + minutos + " minuto(s) e tente de novo.");
    }
}
