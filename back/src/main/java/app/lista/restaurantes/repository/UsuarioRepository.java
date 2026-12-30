package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.entity.Papel;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** O Spring Data cria a consulta a partir do nome do método (findByEmail → WHERE email = ?). */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Busca por parte do nome, sem diferenciar maiúsculas. O Spring Data escapa % e _ sozinho. */
    List<Usuario> findTop20ByPapelAndNomeContainingIgnoreCaseOrderByNomeAsc(Papel papel, String nome);

    List<Usuario> findAllBy(Sort ordem);

    /** Todos de um tipo de conta (ex.: só os usuários normais, sem o admin), em ordem de nome. */
    List<Usuario> findByPapelOrderByNomeAsc(Papel papel);

    /** Garante um admin só: quem tinha papel ADMIN e não é o e-mail do .env volta a ser USUARIO. */
    @Modifying
    @Query("UPDATE Usuario u SET u.papel = :usuario WHERE u.papel = :admin AND u.email <> :email")
    int rebaixarOutrosAdmins(@Param("email") String email,
                             @Param("admin") Papel admin, @Param("usuario") Papel usuario);
}
