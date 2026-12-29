package app.lista.restaurantes.dto;

/**
 * Uma pessoa na página "Amigos": os dados públicos dela e se eu já a sigo.
 * Não inclui o e-mail.
 */
public record AmigoResponse(Long id, String nome, String fotoUrl, boolean euSigo) {
}
