package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.entity.TipoComida;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ListaItemRepository extends JpaRepository<ListaItem, Long> {

    boolean existsByUsuarioIdAndRestauranteId(Long usuarioId, Long restauranteId);

    /**
     * Busca o item só se ele for do usuário. É assim que garantimos que
     * ninguém edita ou apaga o item de outra pessoa.
     */
    @EntityGraph(attributePaths = {"restaurante", "restaurante.criadoPor"})
    Optional<ListaItem> findByIdAndUsuarioId(Long id, Long usuarioId);

    /**
     * Lista de um usuário. status e tipo são opcionais: quando chegam nulos,
     * a condição "(:x IS NULL OR ...)" é sempre verdadeira e o filtro é ignorado.
     * O EntityGraph traz restaurante e autor no mesmo SELECT (evita N+1).
     */
    @EntityGraph(attributePaths = {"restaurante", "restaurante.criadoPor"})
    @Query("""
            SELECT i FROM ListaItem i
            WHERE i.usuario.id = :usuarioId
              AND (:status IS NULL OR i.status = :status)
              AND (:tipo IS NULL OR i.restaurante.tipoComida = :tipo)
            ORDER BY i.atualizadoEm DESC
            """)
    List<ListaItem> buscarDoUsuario(@Param("usuarioId") Long usuarioId,
                                    @Param("status") StatusLista status,
                                    @Param("tipo") TipoComida tipo);

    long countByUsuarioIdAndStatus(Long usuarioId, StatusLista status);

    /**
     * Feed: avaliações ("Já fui") de quem o usuário segue, das mais recentes para as mais antigas.
     * Slice (em vez de Page) não faz o "SELECT COUNT(*)" extra: só diz se existe próxima página,
     * que é o que uma rolagem infinita precisa.
     */
    @EntityGraph(attributePaths = {"usuario", "restaurante", "restaurante.criadoPor"})
    @Query("""
            SELECT i FROM ListaItem i
            WHERE i.status = app.lista.restaurantes.entity.StatusLista.JA_FUI
              AND i.usuario.id IN (
                  SELECT s.seguido.id FROM Seguidor s WHERE s.seguidor.id = :usuarioId)
            ORDER BY i.atualizadoEm DESC, i.id DESC
            """)
    Slice<ListaItem> buscarFeed(@Param("usuarioId") Long usuarioId, Pageable pagina);

    // ---------- Avaliações de um restaurante ----------

    /** Quantas avaliações "Já fui" o restaurante tem com cada nota: linhas [nota, quantidade]. */
    @Query("""
            SELECT i.nota, COUNT(i) FROM ListaItem i
            WHERE i.restaurante.id = :restauranteId
              AND i.status = app.lista.restaurantes.entity.StatusLista.JA_FUI
            GROUP BY i.nota
            """)
    List<Object[]> contarNotas(@Param("restauranteId") Long restauranteId);

    long countByRestauranteIdAndStatus(Long restauranteId, StatusLista status);

    /** As avaliações ("Já fui") deste restaurante feitas por quem eu sigo, das mais recentes. */
    @EntityGraph(attributePaths = {"usuario", "restaurante"})
    @Query("""
            SELECT i FROM ListaItem i
            WHERE i.restaurante.id = :restauranteId
              AND i.status = app.lista.restaurantes.entity.StatusLista.JA_FUI
              AND i.usuario.id IN (
                  SELECT s.seguido.id FROM Seguidor s WHERE s.seguidor.id = :euId)
            ORDER BY i.atualizadoEm DESC, i.id DESC
            """)
    List<ListaItem> buscarDosAmigos(@Param("restauranteId") Long restauranteId, @Param("euId") Long euId);

    /**
     * As outras avaliações ("Já fui") do restaurante: tira as minhas e as de quem eu sigo,
     * que a página já mostra em outro lugar. Sem login, o euId é -1 (ninguém): vem todo mundo.
     */
    @EntityGraph(attributePaths = {"usuario", "restaurante"})
    @Query("""
            SELECT i FROM ListaItem i
            WHERE i.restaurante.id = :restauranteId
              AND i.status = app.lista.restaurantes.entity.StatusLista.JA_FUI
              AND i.usuario.id <> :euId
              AND i.usuario.id NOT IN (
                  SELECT s.seguido.id FROM Seguidor s WHERE s.seguidor.id = :euId)
            ORDER BY i.atualizadoEm DESC, i.id DESC
            """)
    Slice<ListaItem> buscarDosOutros(@Param("restauranteId") Long restauranteId, @Param("euId") Long euId,
                                     Pageable pagina);

    /** Um item com o dono e o restaurante já carregados (para a página da avaliação). */
    @EntityGraph(attributePaths = {"usuario", "restaurante"})
    Optional<ListaItem> findComUsuarioById(Long id);
}
