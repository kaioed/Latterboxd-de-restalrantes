package app.lista.restaurantes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/** Uma foto tirada no restaurante, presa a uma avaliação da lista. */
@Entity
@Table(name = "foto_avaliacao")
@Getter
@Setter
@NoArgsConstructor
public class FotoAvaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lista_item_id", nullable = false)
    private ListaItem listaItem;

    /** JPEG já tratado pelo FotoAvaliacaoService. */
    @Column(nullable = false)
    private byte[] imagem;

    @CreationTimestamp
    @Column(name = "criada_em", nullable = false, updatable = false)
    private Instant criadaEm;

    public FotoAvaliacao(ListaItem listaItem, byte[] imagem) {
        this.listaItem = listaItem;
        this.imagem = imagem;
    }
}
