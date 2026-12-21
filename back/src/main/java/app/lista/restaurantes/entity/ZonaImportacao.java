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

/**
 * Um círculo (centro + raio) cujos restaurantes foram importados do OpenStreetMap.
 * É criado quando aparece um usuário longe de todas as zonas que já existem.
 */
@Entity
@Table(name = "zona_importacao")
@Getter
@Setter
@NoArgsConstructor
public class ZonaImportacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "raio_km", nullable = false)
    private Integer raioKm;

    /** Cidade de quem criou a zona, só para mostrar no painel do admin. */
    @Column(length = 120)
    private String cidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusImportacao status = StatusImportacao.PENDENTE;

    @Column(nullable = false)
    private Integer tentativas = 0;

    /** Quantos restaurantes foram importados. */
    @Column(nullable = false)
    private Integer total = 0;

    @Column(length = 500)
    private String erro;

    @CreationTimestamp
    @Column(name = "criada_em", nullable = false, updatable = false)
    private Instant criadaEm;

    @Column(name = "importada_em")
    private Instant importadaEm;
}
