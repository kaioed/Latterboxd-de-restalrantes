package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.StatusImportacao;
import app.lista.restaurantes.entity.ZonaImportacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ZonaImportacaoRepository extends JpaRepository<ZonaImportacao, Long> {

    List<ZonaImportacao> findAllByOrderByCriadaEmDesc();

    List<ZonaImportacao> findByStatusInAndTentativasLessThan(Collection<StatusImportacao> status, int tentativas);

    List<ZonaImportacao> findByStatus(StatusImportacao status);
}
