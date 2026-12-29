package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.FotoAvaliacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FotoAvaliacaoRepository extends JpaRepository<FotoAvaliacao, Long> {

    /**
     * As fotos de vários itens de uma vez (um SELECT só para a lista ou a página do feed inteira),
     * trazendo apenas os ids: os bytes das imagens não saem do banco aqui.
     */
    @Query("""
            SELECT new app.lista.restaurantes.repository.FotoAvaliacaoRef(f.id, f.listaItem.id)
            FROM FotoAvaliacao f
            WHERE f.listaItem.id IN :itemIds
            ORDER BY f.id
            """)
    List<FotoAvaliacaoRef> buscarRefs(@Param("itemIds") Collection<Long> itemIds);

    long countByListaItemId(Long itemId);

    /** Só os bytes da imagem, para mostrar a foto. */
    @Query("SELECT f.imagem FROM FotoAvaliacao f WHERE f.id = :id")
    Optional<byte[]> buscarImagem(@Param("id") Long id);

    /** A foto, se ela é mesmo do item e o item é mesmo deste usuário. */
    @Query("""
            SELECT f FROM FotoAvaliacao f
            WHERE f.id = :fotoId AND f.listaItem.id = :itemId AND f.listaItem.usuario.id = :usuarioId
            """)
    Optional<FotoAvaliacao> buscarDoUsuario(@Param("usuarioId") Long usuarioId, @Param("itemId") Long itemId,
                                            @Param("fotoId") Long fotoId);

    @Modifying
    @Query("DELETE FROM FotoAvaliacao f WHERE f.listaItem.id = :itemId")
    void apagarDoItem(@Param("itemId") Long itemId);
}
