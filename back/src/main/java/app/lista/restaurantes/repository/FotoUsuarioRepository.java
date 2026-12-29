package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.FotoUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoUsuarioRepository extends JpaRepository<FotoUsuario, Long> {
}
