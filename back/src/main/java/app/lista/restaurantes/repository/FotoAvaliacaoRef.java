package app.lista.restaurantes.repository;

/** Só os ids de uma foto de avaliação, sem os bytes da imagem (para montar os endereços). */
public record FotoAvaliacaoRef(Long id, Long itemId) {
}
