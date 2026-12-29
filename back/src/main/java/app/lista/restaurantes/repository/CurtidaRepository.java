package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.Curtida;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface CurtidaRepository extends JpaRepository<Curtida, Long> {

    boolean existsByUsuarioIdAndListaItemId(Long usuarioId, Long itemId);

    long countByListaItemId(Long itemId);

    /** Devolve quantas linhas apagou (0 se a pessoa não tinha curtido). */
    @Modifying
    @Query("DELETE FROM Curtida c WHERE c.usuario.id = :usuarioId AND c.listaItem.id = :itemId")
    int descurtir(@Param("usuarioId") Long usuarioId, @Param("itemId") Long itemId);

    /** Quantas curtidas cada avaliação tem: linhas [itemId, quantidade]. Um SELECT para a página inteira. */
    @Query("""
            SELECT c.listaItem.id, COUNT(c) FROM Curtida c
            WHERE c.listaItem.id IN :itemIds
            GROUP BY c.listaItem.id
            """)
    List<Object[]> contar(@Param("itemIds") Collection<Long> itemIds);

    /** Destas avaliações, quais eu curti. */
    @Query("SELECT c.listaItem.id FROM Curtida c WHERE c.usuario.id = :usuarioId AND c.listaItem.id IN :itemIds")
    Set<Long> curtidasPor(@Param("usuarioId") Long usuarioId, @Param("itemIds") Collection<Long> itemIds);
}
