package app.lista.restaurantes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    /** Hash BCrypt da senha. A senha em texto puro nunca é guardada. */
    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    /** Tipo de conta. Guardado como texto ("ADMIN"), não como número. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Papel papel = Papel.USUARIO;

    public boolean isAdmin() {
        return papel == Papel.ADMIN;
    }

    /**
     * Onde a pessoa está, ARREDONDADO para ~1 km (2 casas decimais). Nulo se ela ainda
     * não informou. É o centro do raio de "restaurantes perto de mim".
     */
    private Double latitude;

    private Double longitude;

    /** Nome da cidade para mostrar, ex.: "Cambé/PR". */
    @Column(length = 120)
    private String cidade;

    public boolean temLocalizacao() {
        return latitude != null && longitude != null;
    }

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;
}
