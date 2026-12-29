package web.restaurante.dto;

/** Uma avaliação com quem a fez, e as curtidas e comentários dela. */
public record FeedItemResponse(UsuarioResumo usuario, ListaItemResponse avaliacao, InteracaoResponse interacao) {

    public FeedItemResponse {
        interacao = interacao == null ? InteracaoResponse.NENHUMA : interacao;
    }
}
