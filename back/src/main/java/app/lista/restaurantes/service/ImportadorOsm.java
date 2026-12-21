package app.lista.restaurantes.service;

import app.lista.restaurantes.entity.OrigemRestaurante;
import app.lista.restaurantes.entity.Restaurante;
import app.lista.restaurantes.entity.StatusImportacao;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.entity.ZonaImportacao;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.geo.Distancia;
import app.lista.restaurantes.geo.OverpassClient;
import app.lista.restaurantes.geo.OverpassClient.Elemento;
import app.lista.restaurantes.repository.RestauranteRepository;
import app.lista.restaurantes.repository.ZonaImportacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Popula uma zona (círculo de 20 km) com restaurantes do OpenStreetMap.
 *
 * O OSM não tem nota nem popularidade. Para chegar perto de "os mais famosos", damos
 * pontos para quem é mais bem documentado (tem página na Wikipédia/Wikidata, site,
 * Instagram...) e tiramos pontos de redes de fast food. Ficam os N com mais pontos.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImportadorOsm {

    private static final int MAX_TENTATIVAS = 5;

    private final OverpassClient overpass;
    private final RestauranteRepository restaurantes;
    private final ZonaImportacaoRepository zonas;
    private final TransactionTemplate transacao;

    /** Zonas sendo importadas agora (evita importar a mesma zona duas vezes ao mesmo tempo). */
    private final Set<Long> emAndamento = ConcurrentHashMap.newKeySet();

    @Value("${app.osm.maximo-por-zona:50}")
    private int maximoPorZona;

    /** Começa a importação em outra thread: quem chamou não fica esperando. */
    @Async
    public void iniciar(Long zonaId) {
        importar(zonaId);
    }

    /** A cada 30 minutos tenta de novo as zonas que deram erro (ex.: servidor do OSM ocupado). */
    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT30M")
    public void tentarDeNovo() {
        for (ZonaImportacao z : zonas.findByStatusInAndTentativasLessThan(
                List.of(StatusImportacao.PENDENTE, StatusImportacao.ERRO), MAX_TENTATIVAS)) {
            importar(z.getId());
        }
    }

    /** Se a API caiu no meio de uma importação, a zona volta para a fila. */
    @EventListener(ApplicationReadyEvent.class)
    public void aoSubir() {
        transacao.executeWithoutResult(t -> zonas.findByStatus(StatusImportacao.IMPORTANDO)
                .forEach(z -> z.setStatus(StatusImportacao.PENDENTE)));
    }

    public void importar(Long zonaId) {
        if (!emAndamento.add(zonaId)) {
            return; // já está sendo importada
        }
        try {
            ZonaImportacao zona = transacao.execute(t -> {
                ZonaImportacao z = zonas.findById(zonaId).orElseThrow();
                z.setStatus(StatusImportacao.IMPORTANDO);
                z.setTentativas(z.getTentativas() + 1);
                return z;
            });
            log.info("Importando restaurantes do OSM: zona {} ({}, {} km)", zonaId, zona.getCidade(), zona.getRaioKm());

            // Primeiro só os "conhecidos"; se vierem poucos (cidade pequena), busca todos
            List<Elemento> achados = overpass.buscar(zona.getLatitude(), zona.getLongitude(), zona.getRaioKm(), true);
            if (achados.size() < maximoPorZona) {
                achados = overpass.buscar(zona.getLatitude(), zona.getLongitude(), zona.getRaioKm(), false);
            }
            List<Elemento> candidatos = achados;
            int salvos = transacao.execute(t -> gravar(zona, candidatos));

            transacao.executeWithoutResult(t -> {
                ZonaImportacao z = zonas.findById(zonaId).orElseThrow();
                z.setStatus(StatusImportacao.OK);
                z.setTotal(z.getTotal() + salvos);
                z.setErro(null);
                z.setImportadaEm(Instant.now());
            });
            log.info("Zona {}: {} lugares encontrados, {} restaurantes importados", zonaId, achados.size(), salvos);
        } catch (RuntimeException e) {
            log.warn("Importação da zona {} falhou: {}", zonaId, e.getMessage());
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            transacao.executeWithoutResult(t -> zonas.findById(zonaId).ifPresent(z -> {
                z.setStatus(StatusImportacao.ERRO);
                z.setErro(msg.length() > 500 ? msg.substring(0, 500) : msg);
            }));
        } finally {
            emAndamento.remove(zonaId);
        }
    }

    /** Escolhe os melhores candidatos que ainda não estão no banco e salva. */
    private int gravar(ZonaImportacao zona, List<Elemento> achados) {
        List<Elemento> validos = achados.stream()
                .filter(e -> e.latitude() != null && e.longitude() != null && e.tag("name") != null)
                .sorted(Comparator.comparingInt(ImportadorOsm::pontos).reversed())
                .toList();
        if (validos.isEmpty()) {
            return 0;
        }

        Set<String> jaImportados = restaurantes.osmIdsExistentes(validos.stream().map(ImportadorOsm::osmId).toList());
        // Restaurantes que já existem na região, para não duplicar um cadastrado à mão
        double dLat = Distancia.grausLatitude(zona.getRaioKm() + 1);
        double dLng = Distancia.grausLongitude(zona.getRaioKm() + 1, zona.getLatitude());
        List<Restaurante> existentes = new ArrayList<>(restaurantes.noRetangulo(
                zona.getLatitude() - dLat, zona.getLatitude() + dLat,
                zona.getLongitude() - dLng, zona.getLongitude() + dLng));

        int salvos = 0;
        for (Elemento e : validos) {
            if (salvos >= maximoPorZona) {
                break;
            }
            if (jaImportados.contains(osmId(e)) || duplicado(e, existentes)) {
                continue;
            }
            Restaurante r = paraRestaurante(e);
            restaurantes.save(r);
            existentes.add(r);
            salvos++;
        }
        return salvos;
    }

    /** "Fama" aproximada: quanto mais bem documentado no OSM, mais pontos. */
    static int pontos(Elemento e) {
        int p = 0;
        if (e.tag("wikidata") != null || e.tag("wikipedia") != null) p += 6;
        if (e.tag("website") != null || e.tag("contact:website") != null) p += 2;
        if (e.tag("contact:instagram") != null || e.tag("instagram") != null) p += 2;
        if (e.tag("phone") != null || e.tag("contact:phone") != null) p += 1;
        if (e.tag("opening_hours") != null) p += 1;
        if (e.tag("cuisine") != null) p += 1;
        if (e.tag("addr:street") != null) p += 1;
        if ("restaurant".equals(e.tag("amenity"))) p += 1;
        // Redes (McDonald's, Subway...) existem em toda cidade: não são o "famoso local"
        if (e.tag("brand") != null || e.tag("brand:wikidata") != null) p -= 4;
        return p;
    }

    private static String osmId(Elemento e) {
        return e.type() + "/" + e.id();
    }

    /** Mesmo nome (sem acentos/maiúsculas) a menos de 300 m: é o mesmo lugar. */
    private static boolean duplicado(Elemento e, List<Restaurante> existentes) {
        String nome = normalizar(e.tag("name"));
        return existentes.stream().anyMatch(r -> normalizar(r.getNome()).equals(nome)
                && Distancia.km(r.getLatitude(), r.getLongitude(), e.latitude(), e.longitude()) < 0.3);
    }

    private static Restaurante paraRestaurante(Elemento e) {
        Restaurante r = new Restaurante();
        r.setNome(cortar(e.tag("name").trim(), 120));
        r.setEndereco(cortar(endereco(e), 255));
        r.setLatitude(e.latitude());
        r.setLongitude(e.longitude());
        r.setTipoComida(tipo(e));
        r.setInstagram(instagram(e));
        r.setOrigem(OrigemRestaurante.OSM);
        r.setOsmId(osmId(e));
        return r; // criadoPor fica nulo: ninguém do app cadastrou
    }

    /** "Rua X, 123 - Centro, Londrina", com o que o OSM tiver. */
    private static String endereco(Elemento e) {
        StringBuilder sb = new StringBuilder();
        if (e.tag("addr:street") != null) {
            sb.append(e.tag("addr:street"));
            if (e.tag("addr:housenumber") != null) sb.append(", ").append(e.tag("addr:housenumber"));
        }
        String bairro = e.tag("addr:suburb");
        if (bairro != null) sb.append(sb.isEmpty() ? "" : " - ").append(bairro);
        String cidade = e.tag("addr:city");
        if (cidade != null) sb.append(sb.isEmpty() ? "" : ", ").append(cidade);
        return sb.isEmpty() ? "Endereço não informado (veja no mapa)" : sb.toString();
    }

    /** Converte o tipo do OSM (amenity + cuisine) para o TipoComida do app. */
    static TipoComida tipo(Elemento e) {
        String amenity = e.tag("amenity") == null ? "" : e.tag("amenity");
        String c = e.tag("cuisine") == null ? "" : e.tag("cuisine").toLowerCase(Locale.ROOT);
        if (c.contains("pizza")) return TipoComida.PIZZA;
        if (c.contains("sushi") || c.contains("japanese")) return TipoComida.JAPONESA;
        if (c.contains("burger")) return TipoComida.HAMBURGUER;
        if (c.contains("steak_house") || c.contains("barbecue") || c.contains("churrasc")) return TipoComida.CHURRASCO;
        if (c.contains("italian")) return TipoComida.ITALIANA;
        if (c.contains("chinese")) return TipoComida.CHINESA;
        if (c.contains("mexican")) return TipoComida.MEXICANA;
        if (c.contains("arab") || c.contains("lebanese") || c.contains("middle_eastern")) return TipoComida.ARABE;
        if (c.contains("seafood") || c.contains("fish")) return TipoComida.FRUTOS_DO_MAR;
        if (c.contains("vegetarian") || c.contains("vegan")) return TipoComida.VEGETARIANA;
        if (c.contains("brazilian") || c.contains("regional")) return TipoComida.BRASILEIRA;
        if (c.contains("ice_cream") || c.contains("dessert") || c.contains("cake") || c.contains("acai")
                || amenity.equals("ice_cream")) return TipoComida.DOCES;
        if (c.contains("coffee") || amenity.equals("cafe")) return TipoComida.CAFETERIA;
        if (c.contains("sandwich") || c.contains("hot_dog") || amenity.equals("fast_food")) return TipoComida.LANCHES;
        if (amenity.equals("bar") || amenity.equals("pub")) return TipoComida.BAR;
        return TipoComida.OUTRO;
    }

    private static String instagram(Elemento e) {
        String valor = e.tag("contact:instagram") != null ? e.tag("contact:instagram") : e.tag("instagram");
        try {
            return InstagramUtil.normalizar(valor);
        } catch (RegraNegocioException formatoEstranho) {
            return null; // no OSM às vezes vem algo que não é um usuário válido: ignoramos
        }
    }

    private static String normalizar(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).trim();
    }

    private static String cortar(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}
