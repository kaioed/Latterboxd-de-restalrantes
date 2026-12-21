package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.ListaItemResponse;
import app.lista.restaurantes.dto.PerfilResponse;
import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.entity.Seguidor;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.SeguidorRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SeguidorRepository seguidorRepository;
    private final ListaItemRepository listaRepository;
    private final ListaService listaService;

    /** Para encontrar pessoas e seguir. Exige pelo menos 2 letras para não listar todo mundo. */
    @Transactional(readOnly = true)
    public List<UsuarioResumo> buscar(String nome) {
        if (nome == null || nome.trim().length() < 2) {
            throw new RegraNegocioException("Digite pelo menos 2 letras para buscar");
        }
        return usuarioRepository.findTop20ByNomeContainingIgnoreCaseOrderByNomeAsc(nome.trim()).stream()
                .map(UsuarioResumo::de)
                .toList();
    }

    /** @param quemVeId id de quem está olhando, ou null se não estiver logado */
    @Transactional(readOnly = true)
    public PerfilResponse perfil(Long id, Long quemVeId) {
        Usuario u = buscarUsuario(id);
        Boolean euSigo = quemVeId == null ? null : seguidorRepository.existsBySeguidorIdAndSeguidoId(quemVeId, id);
        return new PerfilResponse(
                u.getId(),
                u.getNome(),
                u.getFotoUrl(),
                u.getCriadoEm(),
                seguidorRepository.countBySeguidoId(id),
                seguidorRepository.countBySeguidorId(id),
                listaRepository.countByUsuarioIdAndStatus(id, StatusLista.JA_FUI),
                listaRepository.countByUsuarioIdAndStatus(id, StatusLista.QUERO_IR),
                euSigo
        );
    }

    @Transactional(readOnly = true)
    public List<ListaItemResponse> lista(Long id, StatusLista status, TipoComida tipo) {
        buscarUsuario(id); // 404 se não existir, em vez de devolver lista vazia
        return listaService.listar(id, status, tipo);
    }

    /**
     * Seguir é "idempotente": chamar duas vezes tem o mesmo efeito que chamar uma.
     * Se já segue, não faz nada e não dá erro. Isso evita problemas com duplo clique no app.
     */
    @Transactional
    public void seguir(Long meuId, Long alvoId) {
        if (meuId.equals(alvoId)) {
            throw new RegraNegocioException("Você não pode seguir a si mesmo");
        }
        Usuario alvo = buscarUsuario(alvoId);
        if (!seguidorRepository.existsBySeguidorIdAndSeguidoId(meuId, alvoId)) {
            seguidorRepository.save(new Seguidor(usuarioRepository.getReferenceById(meuId), alvo));
        }
    }

    /** Também idempotente: deixar de seguir quem você não segue simplesmente não faz nada. */
    @Transactional
    public void deixarDeSeguir(Long meuId, Long alvoId) {
        buscarUsuario(alvoId);
        seguidorRepository.deixarDeSeguir(meuId, alvoId);
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário " + id + " não encontrado"));
    }
}
