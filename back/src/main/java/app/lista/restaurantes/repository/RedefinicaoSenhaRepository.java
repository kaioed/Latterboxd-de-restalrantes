package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.RedefinicaoSenha;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface RedefinicaoSenhaRepository extends JpaRepository<RedefinicaoSenha, Long> {

    @EntityGraph(attributePaths = "usuario")
    Optional<RedefinicaoSenha> findByTokenHash(String tokenHash);

    /** Já pediu há pouco tempo? (evita encher a caixa de alguém clicando várias vezes) */
    boolean existsByUsuarioIdAndCriadoEmAfter(Long usuarioId, Instant desde);

    /** Anula os links ainda abertos do usuário: só o mais novo (ou nenhum) continua valendo. */
    @Modifying
    @Query("UPDATE RedefinicaoSenha r SET r.usadoEm = :agora WHERE r.usuario.id = :usuarioId AND r.usadoEm IS NULL")
    int anularAbertos(@Param("usuarioId") Long usuarioId, @Param("agora") Instant agora);
}
