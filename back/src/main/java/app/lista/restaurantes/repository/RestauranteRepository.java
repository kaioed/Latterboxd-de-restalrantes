package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.Restaurante;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * O Spring Data gera a implementação em tempo de execução.
 * JpaRepository traz save, findById, findAll, delete...
 * JpaSpecificationExecutor permite montar filtros opcionais (veja RestauranteFiltros).
 */
public interface RestauranteRepository
        extends JpaRepository<Restaurante, Long>, JpaSpecificationExecutor<Restaurante> {

    /**
     * Mesma busca do JpaSpecificationExecutor, mas já traz o autor no mesmo SELECT (JOIN).
     * Sem isso, listar 50 restaurantes faria 1 consulta + 50 para buscar cada autor (problema "N+1").
     */
    @Override
    @EntityGraph(attributePaths = "criadoPor")
    List<Restaurante> findAll(Specification<Restaurante> spec, Sort sort);

    /** Quais destes ids do OpenStreetMap já foram importados. */
    @Query("SELECT r.osmId FROM Restaurante r WHERE r.osmId IN :ids")
    Set<String> osmIdsExistentes(@Param("ids") Collection<String> ids);

    Optional<Restaurante> findByOsmId(String osmId);

    /**
     * Restaurantes cujo nome contém o texto ou se parece com ele, ignorando maiúsculas e acentos
     * (sem_acento e word_similarity vêm da migração V8). Devolve pares [id, semelhança de 0 a 1],
     * do mais parecido para o menos. A ordem final (começa com / contém / parecido, distância)
     * é decidida no RestauranteService.
     */
    @Query(value = """
            SELECT r.id, word_similarity(sem_acento(:texto), sem_acento(r.nome)) AS semelhanca
            FROM restaurante r
            WHERE strpos(sem_acento(r.nome), sem_acento(:texto)) > 0
               OR word_similarity(sem_acento(:texto), sem_acento(r.nome)) >= :minimo
            ORDER BY semelhanca DESC, r.nome
            LIMIT :limite
            """, nativeQuery = true)
    List<Object[]> parecidosComNome(@Param("texto") String texto, @Param("minimo") double minimo,
                                    @Param("limite") int limite);

    /** Restaurantes dentro de um retângulo (latitude/longitude mínimas e máximas). */
    @Query("""
            SELECT r FROM Restaurante r
            WHERE r.latitude BETWEEN :latMin AND :latMax AND r.longitude BETWEEN :lngMin AND :lngMax
            """)
    List<Restaurante> noRetangulo(@Param("latMin") double latMin, @Param("latMax") double latMax,
                                  @Param("lngMin") double lngMin, @Param("lngMax") double lngMax);
}
