package app.lista.restaurantes.dto;

import java.util.List;

/**
 * Um pedaço de uma lista longa. O front pede ?pagina=0, depois 1, 2...
 * enquanto temMais for true.
 */
public record PaginaResponse<T>(List<T> itens, int pagina, int tamanho, boolean temMais) {
}
