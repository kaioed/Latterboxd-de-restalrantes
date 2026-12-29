package app.lista.restaurantes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/** Um aviso para "destinatario" sobre algo que "autor" fez. */
@Entity
@Table(name = "notificacao")
@Getter
@Setter
@NoArgsConstructor
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinatario_id", nullable = false)
    private Usuario destinatario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoNotificacao tipo;

    /** A avaliação curtida ou comentada (vazio em SEGUIU). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lista_item_id")
    private ListaItem listaItem;

    /** O comentário (só em COMENTOU e RESPONDEU). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comentario_id")
    private Comentario comentario;

    @Column(nullable = false)
    private boolean lida;

    @CreationTimestamp
    @Column(name = "criada_em", nullable = false, updatable = false)
    private Instant criadaEm;

    public Notificacao(Usuario destinatario, Usuario autor, TipoNotificacao tipo, ListaItem listaItem,
                       Comentario comentario) {
        this.destinatario = destinatario;
        this.autor = autor;
        this.tipo = tipo;
        this.listaItem = listaItem;
        this.comentario = comentario;
    }
}
