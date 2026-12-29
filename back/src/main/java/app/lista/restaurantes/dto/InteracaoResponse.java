package app.lista.restaurantes.dto;

/** Curtidas e comentários de uma avaliação. euCurti: se quem está vendo curtiu. */
public record InteracaoResponse(long curtidas, boolean euCurti, long comentarios) {

    public static final InteracaoResponse NENHUMA = new InteracaoResponse(0, false, 0);
}
