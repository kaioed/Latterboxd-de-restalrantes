package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.RestauranteRequest;
import app.lista.restaurantes.dto.RestauranteResponse;
import app.lista.restaurantes.dto.SugestaoRestauranteResponse;
import app.lista.restaurantes.entity.OrigemRestaurante;
import app.lista.restaurantes.entity.Restaurante;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.exception.AcessoNegadoException;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.geo.Distancia;
import app.lista.restaurantes.repository.RestauranteFiltros;
import app.lista.restaurantes.repository.RestauranteRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor // Lombok gera o construtor; o Spring injeta o repository por ele
public class RestauranteService {

    private final RestauranteRepository repository;
    private final UsuarioRepository usuarioRepository;

    /**
     * lat/lng/raioKm opcionais: quando vêm, só os restaurantes dentro do círculo
     * ("perto de mim"), do mais perto para o mais longe.
     */
    @Transactional(readOnly = true)
    public List<RestauranteResponse> listar(TipoComida tipo, String busca, Double lat, Double lng, Double raioKm) {
        List<Specification<Restaurante>> filtros = new ArrayList<>();
        if (tipo != null) {
            filtros.add(RestauranteFiltros.doTipo(tipo));
        }
        if (busca != null && !busca.isBlank()) {
            filtros.add(RestauranteFiltros.nomeContem(busca.trim()));
        }
        boolean perto = lat != null && lng != null && raioKm != null;
        if (perto) {
            filtros.add(RestauranteFiltros.noQuadrado(lat, lng, raioKm));
        }
        Specification<Restaurante> where = Specification.allOf(filtros);

        List<Restaurante> achados = repository.findAll(where, Sort.by("nome"));
        if (perto) {
            // O banco devolveu um quadrado; aqui cortamos os cantos (fica o círculo) e ordenamos por distância
            achados = achados.stream()
                    .filter(r -> Distancia.km(lat, lng, r.getLatitude(), r.getLongitude()) <= raioKm)
                    .sorted(Comparator.comparingDouble(r -> Distancia.km(lat, lng, r.getLatitude(), r.getLongitude())))
                    .toList();
        }
        return achados.stream().map(RestauranteResponse::de).toList();
    }

    /** Quantos candidatos pedir ao banco antes de ordenar (o resultado final é menor). */
    private static final int CANDIDATOS = 60;

    /**
     * Sugestões enquanto a pessoa digita o nome. Ignora maiúsculas e acentos e tolera erros
     * de digitação. Ordem: primeiro os nomes que começam com o texto (ou que têm uma palavra que
     * começa com ele), depois os que contêm, depois os só parecidos. Em cada grupo, se veio
     * lat/lng, do mais perto ao mais longe; senão, do mais parecido ao menos.
     */
    @Transactional(readOnly = true)
    public List<SugestaoRestauranteResponse> sugestoes(String texto, Double lat, Double lng, int limite) {
        String busca = texto == null ? "" : texto.trim();
        if (busca.length() < 2) {
            return List.of();
        }
        Map<Long, Double> semelhanca = new HashMap<>();
        for (Object[] linha : repository.parecidosComNome(busca, RestauranteFiltros.SEMELHANCA_MINIMA, CANDIDATOS)) {
            semelhanca.put(((Number) linha[0]).longValue(), ((Number) linha[1]).doubleValue());
        }
        String t = simplificar(busca);
        boolean temLocal = lat != null && lng != null;
        record Candidato(Restaurante r, int grupo, double semelhanca, Double km) {
        }
        return repository.findAllById(semelhanca.keySet()).stream()
                .map(r -> new Candidato(r, grupo(simplificar(r.getNome()), t), semelhanca.get(r.getId()),
                        temLocal ? Distancia.km(lat, lng, r.getLatitude(), r.getLongitude()) : null))
                .sorted(Comparator.comparingInt(Candidato::grupo)
                        .thenComparingDouble(c -> temLocal ? c.km() : -c.semelhanca())
                        .thenComparing(c -> c.r().getNome()))
                .limit(limite)
                .map(c -> new SugestaoRestauranteResponse(c.r().getId(), c.r().getNome(), c.r().getEndereco(),
                        c.r().getTipoComida(), c.km() == null ? null : Math.round(c.km() * 10) / 10.0))
                .toList();
    }

    /** 0 = começa com o texto (o nome ou uma palavra dele), 1 = contém, 2 = só parecido. */
    private static int grupo(String nome, String texto) {
        if (nome.startsWith(texto) || nome.contains(" " + texto)) {
            return 0;
        }
        return nome.contains(texto) ? 1 : 2;
    }

    /** Minúsculas e sem acento, como a função sem_acento do banco. */
    private static String simplificar(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    @Transactional(readOnly = true)
    public RestauranteResponse buscarPorId(Long id) {
        return RestauranteResponse.de(buscarEntidade(id));
    }

    /** Só o admin cadastra (SecurityConfig). Usuários comuns só adicionam restaurantes existentes à lista. */
    @Transactional
    public RestauranteResponse criar(RestauranteRequest dados, Long usuarioId) {
        Restaurante r = new Restaurante();
        copiarDados(dados, r);
        if (dados.osmId() != null && !dados.osmId().isBlank()) {
            // Dados vieram da pesquisa no OpenStreetMap: guarda de qual lugar, e dá o crédito ao OSM
            repository.findByOsmId(dados.osmId()).ifPresent(existente -> {
                throw new RegraNegocioException("Este estabelecimento já está cadastrado: \"" + existente.getNome() + "\"");
            });
            r.setOsmId(dados.osmId());
            r.setOrigem(OrigemRestaurante.OSM);
        }
        r.setCriadoPor(buscarUsuario(usuarioId));
        return RestauranteResponse.de(repository.save(r));
    }

    @Transactional
    public RestauranteResponse atualizar(Long id, RestauranteRequest dados, Long usuarioId, boolean admin) {
        Restaurante r = buscarEntidade(id);
        // O admin edita qualquer um (sem virar o autor). Um usuário comum só edita o que ele
        // mesmo cadastrou antes de o cadastro virar exclusivo do admin.
        // Importados do OpenStreetMap e restaurantes sem autor: só o admin. (Antes, qualquer
        // usuário logado podia editar um restaurante sem autor e virar o "dono" dele.)
        if (!admin) {
            if (r.getOrigem() == OrigemRestaurante.OSM) {
                throw new AcessoNegadoException("Restaurantes importados do OpenStreetMap só podem ser editados pelo administrador");
            }
            if (r.getCriadoPor() == null || !r.getCriadoPor().getId().equals(usuarioId)) {
                throw new AcessoNegadoException("Só quem cadastrou o restaurante pode editá-lo");
            }
        }
        copiarDados(dados, r);
        // Não precisa chamar save: dentro da transação, o Hibernate
        // detecta a alteração e faz o UPDATE sozinho ao final.
        return RestauranteResponse.de(r);
    }

    /** Só o admin chega aqui (SecurityConfig). Os itens de lista vão junto (ON DELETE CASCADE). */
    @Transactional
    public void excluir(Long id) {
        repository.delete(buscarEntidade(id));
    }

    private Restaurante buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Restaurante " + id + " não encontrado"));
    }

    private Usuario buscarUsuario(Long id) {
        // O token pode ser válido mesmo se a conta tiver sido apagada depois
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário " + id + " não encontrado"));
    }

    private void copiarDados(RestauranteRequest dados, Restaurante r) {
        r.setNome(dados.nome().trim());
        r.setEndereco(dados.endereco().trim());
        r.setLatitude(dados.latitude());
        r.setLongitude(dados.longitude());
        r.setTipoComida(dados.tipoComida());
        r.setInstagram(InstagramUtil.normalizar(dados.instagram()));
    }
}
