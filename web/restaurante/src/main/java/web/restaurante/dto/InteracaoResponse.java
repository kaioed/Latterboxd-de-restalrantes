package web.restaurante.dto;

/** Curtidas e comentários de uma avaliação. euCurti: se eu (quem está vendo) curti. */
public record InteracaoResponse(long curtidas, boolean euCurti, long comentarios) {

    public static final InteracaoResponse NENHUMA = new InteracaoResponse(0, false, 0);
}
