package web.restaurante.dto;

/** Uma pessoa na página "Amigos" (veja GET /usuarios/todos na API). */
public record AmigoResponse(Long id, String nome, String fotoUrl, boolean euSigo) {

    /** Para reaproveitar o fragmento do avatar (foto ou iniciais). */
    public UsuarioResumo resumo() {
        return new UsuarioResumo(id, nome, fotoUrl);
    }
}
