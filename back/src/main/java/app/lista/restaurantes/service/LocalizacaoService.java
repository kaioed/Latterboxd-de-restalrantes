package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.CidadeRequest;
import app.lista.restaurantes.dto.LocalizacaoRequest;
import app.lista.restaurantes.dto.LocalizacaoResponse;
import app.lista.restaurantes.entity.StatusImportacao;
import app.lista.restaurantes.entity.Usuario;
import app.lista.restaurantes.entity.ZonaImportacao;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.geo.Distancia;
import app.lista.restaurantes.geo.NominatimClient;
import app.lista.restaurantes.geo.NominatimClient.Lugar;
import app.lista.restaurantes.repository.UsuarioRepository;
import app.lista.restaurantes.repository.ZonaImportacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;

import java.util.Locale;

/**
 * Guarda onde o usuário está e, se for uma região nova, manda popular os restaurantes dela.
 * "Região" aqui é um círculo de raio fixo (app.localizacao.raio-km, hoje 10 km) em volta da pessoa.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocalizacaoService {

    private final NominatimClient nominatim;
    private final UsuarioRepository usuarios;
    private final ZonaImportacaoRepository zonas;
    private final ImportadorOsm importador;
    private final TransactionTemplate transacao;

    @Value("${app.localizacao.raio-km:10}")
    private int raioKm;

    /**
     * Se já existe uma zona com centro a menos desta distância, o usuário está coberto
     * por ela e não criamos outra (raio de 10 km - margem de 3 km).
     */
    @Value("${app.localizacao.cobertura-km:7}")
    private int coberturaKm;

    public int getRaioKm() {
        return raioKm;
    }

    public LocalizacaoResponse porCoordenadas(Long usuarioId, LocalizacaoRequest dados) {
        // A chamada ao Nominatim fica FORA da transação: não seguramos o banco esperando a internet
        Lugar lugar = consultar(() -> nominatim.reverso(dados.latitude(), dados.longitude()))
                .orElseGet(() -> new Lugar(dados.latitude(), dados.longitude(), "Local sem nome"));
        return salvar(usuarioId, lugar);
    }

    public LocalizacaoResponse porCidade(Long usuarioId, CidadeRequest dados) {
        String uf = dados.uf().toUpperCase(Locale.ROOT);
        Lugar lugar = consultar(() -> nominatim.buscar(dados.cidade().trim(), uf))
                .orElseThrow(() -> new RegraNegocioException(
                        "Não encontrei \"" + dados.cidade().trim() + "/" + uf + "\". Confira o nome da cidade."));
        return salvar(usuarioId, lugar);
    }

    private LocalizacaoResponse salvar(Long usuarioId, Lugar lugar) {
        double lat = Distancia.arredondar(lugar.latitude());
        double lng = Distancia.arredondar(lugar.longitude());

        // Grava o usuário e descobre se precisa criar uma zona nova, numa transação só
        Long zonaNova = transacao.execute(t -> {
            Usuario u = usuarios.findById(usuarioId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
            u.setLatitude(lat);
            u.setLongitude(lng);
            u.setCidade(lugar.cidade());
            return criarZonaSeNecessario(lat, lng, lugar.cidade());
        });

        if (zonaNova != null) {
            importador.iniciar(zonaNova); // roda em segundo plano (@Async)
        }
        Usuario u = usuarios.findById(usuarioId).orElseThrow();
        return LocalizacaoResponse.de(u, raioKm, zonaNova != null);
    }

    /** Devolve o id da zona criada, ou null se o ponto já está coberto por uma zona. */
    private Long criarZonaSeNecessario(double lat, double lng, String cidade) {
        boolean coberto = zonas.findAll().stream().anyMatch(z ->
                Distancia.km(z.getLatitude(), z.getLongitude(), lat, lng) <= coberturaKm);
        if (coberto) {
            return null;
        }
        ZonaImportacao z = new ZonaImportacao();
        z.setLatitude(lat);
        z.setLongitude(lng);
        z.setRaioKm(raioKm);
        z.setCidade(cidade);
        z.setStatus(StatusImportacao.PENDENTE);
        zonas.save(z);
        log.info("Nova zona de importação {} em {}", z.getId(), cidade);
        return z.getId();
    }

    private static <T> T consultar(java.util.function.Supplier<T> chamada) {
        try {
            return chamada.get();
        } catch (RestClientException e) {
            log.warn("Nominatim falhou: {}", e.getMessage());
            throw new RegraNegocioException("O serviço de mapas não respondeu. Tente de novo em instantes.");
        }
    }
}
