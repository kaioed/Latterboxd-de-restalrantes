package app.lista.restaurantes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A foto de perfil de um usuário (no máximo uma). O id é o próprio id do usuário. */
@Entity
@Table(name = "foto_usuario")
@Getter
@Setter
@NoArgsConstructor
public class FotoUsuario {

    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    /** JPEG de 320x320 já tratado pelo FotoService. */
    @Column(nullable = false)
    private byte[] imagem;

    @Column(name = "atualizada_em", nullable = false)
    private Instant atualizadaEm;

    public FotoUsuario(Long usuarioId) {
        this.usuarioId = usuarioId;
    }
}
