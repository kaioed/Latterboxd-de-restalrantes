package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.Notificacao;
import app.lista.restaurantes.entity.TipoNotificacao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    /** As minhas, das mais novas para as mais antigas, já com quem fez, a avaliação e o comentário. */
    @EntityGraph(attributePaths = {"autor", "listaItem", "listaItem.restaurante", "comentario"})
    Slice<Notificacao> findByDestinatarioIdOrderByCriadaEmDescIdDesc(Long destinatarioId, Pageable pagina);

    long countByDestinatarioIdAndLidaFalse(Long destinatarioId);

    @Modifying
    @Query("UPDATE Notificacao n SET n.lida = true WHERE n.destinatario.id = :destinatarioId AND n.lida = false")
    int marcarTodasComoLidas(@Param("destinatarioId") Long destinatarioId);

    /** Desfez a ação (descurtiu, deixou de seguir): o aviso some. */
    @Modifying
    @Query("""
            DELETE FROM Notificacao n
            WHERE n.autor.id = :autorId AND n.destinatario.id = :destinatarioId AND n.tipo = :tipo
              AND (:itemId IS NULL OR n.listaItem.id = :itemId)
            """)
    void apagar(@Param("autorId") Long autorId, @Param("destinatarioId") Long destinatarioId,
                @Param("tipo") TipoNotificacao tipo, @Param("itemId") Long itemId);

    /** Quem já comentou nesta avaliação (para avisar que a conversa continuou). */
    @Query("SELECT DISTINCT c.usuario.id FROM Comentario c WHERE c.listaItem.id = :itemId")
    List<Long> quemComentou(@Param("itemId") Long itemId);
}
