package app.lista.restaurantes.entity;

/** O que aconteceu para gerar a notificação. */
public enum TipoNotificacao {
    /** Começou a seguir você. */
    SEGUIU,
    /** Curtiu sua avaliação. */
    CURTIU,
    /** Comentou na sua avaliação. */
    COMENTOU,
    /** Comentou numa avaliação (de outra pessoa) em que você também comentou. */
    RESPONDEU
}
