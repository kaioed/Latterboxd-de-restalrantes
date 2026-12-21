package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.UsuarioAdminResponse;
import app.lista.restaurantes.dto.ZonaResponse;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.UsuarioRepository;
import app.lista.restaurantes.repository.ZonaImportacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Ações do painel do administrador. O SecurityConfig já barrou quem não é admin. */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UsuarioRepository usuarios;
    private final ZonaImportacaoRepository zonas;
    private final ImportadorOsm importador;

    @Transactional(readOnly = true)
    public List<ZonaResponse> listarZonas() {
        return zonas.findAllByOrderByCriadaEmDesc().stream().map(ZonaResponse::de).toList();
    }

    /** Importa de novo (ex.: deu erro, ou passou um tempo e surgiram lugares novos no OSM). */
    public void importarZona(Long id) {
        if (!zonas.existsById(id)) {
            throw new RecursoNaoEncontradoException("Zona " + id + " não encontrada");
        }
        importador.iniciar(id);
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listarUsuarios() {
        return usuarios.findAllBy(Sort.by("nome")).stream().map(UsuarioAdminResponse::de).toList();
    }

    /**
     * Apaga a conta. Pelo banco (ON DELETE): a lista e os "seguir" dela somem,
     * e os restaurantes que ela cadastrou ficam sem autor.
     */
    @Transactional
    public void excluirUsuario(Long id) {
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário " + id + " não encontrado"));
        if (u.isAdmin()) {
            throw new RegraNegocioException("A conta de administrador não pode ser excluída");
        }
        usuarios.delete(u);
    }
}
