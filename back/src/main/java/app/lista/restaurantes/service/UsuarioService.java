package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.AmigoResponse;
import app.lista.restaurantes.dto.ListaItemResponse;
import app.lista.restaurantes.dto.PerfilResponse;
import app.lista.restaurantes.dto.UsuarioResumo;
import app.lista.restaurantes.entity.Papel;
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

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SeguidorRepository seguidorRepository;
    private final ListaItemRepository listaRepository;
    private final ListaService listaService;
    private final NotificacaoService notificacaoService;

    /**
     * Para encontrar pessoas e seguir. Exige pelo menos 2 letras para não listar todo mundo.
     * Só usuários normais: a conta de administrador não aparece para os outros.
     */
    @Transactional(readOnly = true)
    public List<UsuarioResumo> buscar(String nome) {
        if (nome == null || nome.trim().length() < 2) {
            throw new RegraNegocioException("Digite pelo menos 2 letras para buscar");
        }
        return usuarioRepository.findTop20ByPapelAndNomeContainingIgnoreCaseOrderByNomeAsc(Papel.USUARIO, nome.trim()).stream()
                .map(UsuarioResumo::de)
                .toList();
    }

    /**
     * Página "Amigos": todos os usuários normais (o admin fica de fora), menos eu mesmo.
     * Quem eu sigo vem primeiro; dentro de cada grupo, por nome. Enquanto o app tem poucas
     * pessoas isso cabe numa página só; com muitas, vale paginar.
     */
    @Transactional(readOnly = true)
    public List<AmigoResponse> todos(Long meuId) {
        Set<Long> sigo = seguidorRepository.idsQueSegue(meuId);
        return usuarioRepository.findByPapelOrderByNomeAsc(Papel.USUARIO).stream()
                .filter(u -> !u.getId().equals(meuId))
                .map(u -> new AmigoResponse(u.getId(), u.getNome(), u.getFotoUrl(), sigo.contains(u.getId())))
                .sorted(Comparator.comparing(AmigoResponse::euSigo).reversed()) // estável: mantém a ordem de nome
                .toList();
    }

    /** @param quemVeId id de quem está olhando, ou null se não estiver logado */
    @Transactional(readOnly = true)
    public PerfilResponse perfil(Long id, Long quemVeId) {
        Usuario u = buscarVisivel(id, quemVeId);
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

    /** @param quemVeId id de quem está olhando, ou null se não estiver logado */
    @Transactional(readOnly = true)
    public List<ListaItemResponse> lista(Long id, Long quemVeId, StatusLista status, TipoComida tipo) {
        buscarVisivel(id, quemVeId); // 404 se não existir (ou for o admin), em vez de devolver lista vazia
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
        Usuario alvo = buscarVisivel(alvoId, meuId); // o admin não pode ser seguido
        if (!seguidorRepository.existsBySeguidorIdAndSeguidoId(meuId, alvoId)) {
            Usuario eu = usuarioRepository.getReferenceById(meuId);
            seguidorRepository.save(new Seguidor(eu, alvo));
            notificacaoService.seguiu(eu, alvo);
        }
    }

    /** Também idempotente: deixar de seguir quem você não segue simplesmente não faz nada. */
    @Transactional
    public void deixarDeSeguir(Long meuId, Long alvoId) {
        buscarUsuario(alvoId);
        seguidorRepository.deixarDeSeguir(meuId, alvoId);
        notificacaoService.deixouDeSeguir(meuId, alvoId); // o aviso "começou a seguir você" some
    }

    /**
     * Como buscarUsuario, mas a conta de administrador só existe para ela mesma: para os outros
     * (e para quem não está logado) responde 404, como se não existisse.
     */
    private Usuario buscarVisivel(Long id, Long quemVeId) {
        Usuario u = buscarUsuario(id);
        if (u.isAdmin() && !id.equals(quemVeId)) {
            throw new RecursoNaoEncontradoException("Usuário " + id + " não encontrado");
        }
        return u;
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário " + id + " não encontrado"));
    }
}
