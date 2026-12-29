package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.Comentario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    /** Os comentários de uma avaliação, dos mais antigos para os mais novos (como uma conversa). */
    @EntityGraph(attributePaths = {"usuario"})
    List<Comentario> findByListaItemIdOrderByIdAsc(Long itemId);

    long countByListaItemId(Long itemId);

    /** O comentário, se ele é mesmo desta avaliação (com o autor e o dono da avaliação já carregados). */
    @EntityGraph(attributePaths = {"usuario", "listaItem", "listaItem.usuario"})
    Optional<Comentario> findByIdAndListaItemId(Long id, Long itemId);

    /** Quantos comentários cada avaliação tem: linhas [itemId, quantidade]. */
    @Query("""
            SELECT c.listaItem.id, COUNT(c) FROM Comentario c
            WHERE c.listaItem.id IN :itemIds
            GROUP BY c.listaItem.id
            """)
    List<Object[]> contar(@Param("itemIds") Collection<Long> itemIds);
}
