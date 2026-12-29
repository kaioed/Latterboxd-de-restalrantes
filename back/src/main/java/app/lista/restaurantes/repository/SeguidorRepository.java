package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.Seguidor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeguidorRepository extends JpaRepository<Seguidor, Long> {

    boolean existsBySeguidorIdAndSeguidoId(Long seguidorId, Long seguidoId);

    /** Quantas pessoas seguem este usuário. */
    long countBySeguidoId(Long seguidoId);

    /** Quantas pessoas este usuário segue. */
    long countBySeguidorId(Long seguidorId);

    /** Os ids de quem este usuário segue (para marcar "Seguindo" numa lista de pessoas). */
    @Query("SELECT s.seguido.id FROM Seguidor s WHERE s.seguidor.id = :seguidorId")
    java.util.Set<Long> idsQueSegue(@Param("seguidorId") Long seguidorId);

    /** Um DELETE direto no banco, sem precisar carregar a entidade antes. */
    @Modifying
    @Query("DELETE FROM Seguidor s WHERE s.seguidor.id = :seguidorId AND s.seguido.id = :seguidoId")
    int deixarDeSeguir(@Param("seguidorId") Long seguidorId, @Param("seguidoId") Long seguidoId);
}
