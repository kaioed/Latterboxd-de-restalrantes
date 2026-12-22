package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.PesquisaRestauranteResponse;
import app.lista.restaurantes.entity.Restaurante;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.geo.Distancia;
import app.lista.restaurantes.geo.NominatimClient;
import app.lista.restaurantes.geo.NominatimClient.Resultado;
import app.lista.restaurantes.geo.OverpassClient;
import app.lista.restaurantes.geo.OverpassClient.Elemento;
import app.lista.restaurantes.repository.RestauranteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Cadastro do admin: a partir só do nome e do endereço, descobre o resto no OpenStreetMap.
 *
 * 1. Pergunta ao Nominatim por "nome, endereço". Se o estabelecimento está no OSM, ele costuma
 *    vir direto, com as tags (tipo de cozinha, Instagram, site...).
 * 2. Se não veio, acha a coordenada do endereço e pede ao Overpass os lugares de comer a até
 *    250 m dali; fica o de nome mais parecido com o digitado.
 * 3. Se nem assim, usa só a coordenada do endereço e chuta o tipo pelo nome ("Pizzaria X" = pizza).
 *
 * Nada é salvo aqui: o resultado volta para o formulário, e o admin confere antes de salvar.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PesquisaRestauranteService {

    /** Até onde, em volta do endereço, procuramos o estabelecimento. */
    private static final int RAIO_METROS = 250;

    /** Tipos de lugar do OSM que contam como restaurante (os mesmos do OverpassClient). */
    private static final Set<String> LUGARES_DE_COMER =
            Set.of("restaurant", "cafe", "bar", "pub", "fast_food", "ice_cream", "food_court");

    /**
     * Palavras que não ajudam a comparar nomes: artigos e o "tipo" do lugar.
     * Sem isso, "Pizzaria do João" pareceria com "Veneza Pizzaria" só por causa de "pizzaria".
     */
    private static final Set<String> PALAVRAS_VAZIAS = Set.of(
            "o", "a", "os", "as", "do", "da", "dos", "das", "de", "e", "the", "and",
            "restaurante", "restaurant", "lanchonete", "lanches", "pizzaria", "pizza", "pizzas", "bar",
            "cafe", "cafeteria", "padaria", "churrascaria", "hamburgueria", "sorveteria", "pastelaria",
            "sushi", "temakeria", "choperia", "boteco", "food", "grill");

    private final NominatimClient nominatim;
    private final OverpassClient overpass;
    private final RestauranteRepository restaurantes;

    @Transactional(readOnly = true)
    public PesquisaRestauranteResponse pesquisar(String nome, String endereco) {
        nome = nome.trim();
        endereco = endereco.trim();
        List<String> avisos = new ArrayList<>();
        try {
            // 1. O estabelecimento pelo nome + endereço
            List<Resultado> porNome = nominatim.pesquisar(nome + ", " + endereco, 5);
            String nomeDigitado = nome;
            Elemento achado = porNome.stream()
                    .filter(r -> "amenity".equals(r.categoria()) && LUGARES_DE_COMER.contains(r.tipo()))
                    .filter(r -> semelhanca(nomeDigitado, r.name()) >= 0.5)
                    .findFirst().map(PesquisaRestauranteService::paraElemento).orElse(null);

            double lat;
            double lng;
            if (achado != null) {
                lat = achado.latitude();
                lng = achado.longitude();
            } else {
                // 2. A coordenada do endereço e os lugares de comer em volta dela
                List<Resultado> porEndereco = nominatim.pesquisar(endereco, 1);
                Resultado lugar = !porEndereco.isEmpty() ? porEndereco.getFirst()
                        : !porNome.isEmpty() ? porNome.getFirst() : null;
                if (lugar == null) {
                    throw new RegraNegocioException("Não encontramos esse endereço. Confira e inclua o número e a cidade "
                            + "(ex.: Rua Pará, 1000, Londrina).");
                }
                lat = lugar.latitude();
                lng = lugar.longitude();
                try {
                    achado = maisParecido(nome, overpass.buscarPerto(lat, lng, RAIO_METROS));
                } catch (RuntimeException e) {
                    log.warn("Overpass indisponível na pesquisa do cadastro: {}", e.getMessage());
                    avisos.add("O serviço que procura estabelecimentos perto do endereço está ocupado agora. "
                            + "Usamos só o endereço; se quiser, pesquise de novo em alguns minutos.");
                }
                if (achado != null) {
                    lat = achado.latitude();
                    lng = achado.longitude();
                }
            }
            return montar(nome, endereco, achado, lat, lng, avisos);
        } catch (RegraNegocioException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("Pesquisa de restaurante falhou: {}", e.getMessage());
            throw new RegraNegocioException("Não foi possível pesquisar agora: o serviço do OpenStreetMap não respondeu. "
                    + "Tente de novo daqui a pouco.");
        }
    }

    private PesquisaRestauranteResponse montar(String nome, String endereco, Elemento achado,
                                               double lat, double lng, List<String> avisos) {
        TipoComida tipo;
        String instagram = null;
        String osmId = null;
        String nomeNoMapa = null;
        if (achado != null) {
            tipo = ImportadorOsm.tipo(achado);
            if (tipo == TipoComida.OUTRO) {
                tipo = tipoPeloNome(nome); // o OSM não diz a cozinha: tenta pelo nome
            }
            instagram = ImportadorOsm.instagram(achado);
            osmId = ImportadorOsm.osmId(achado);
            nomeNoMapa = achado.tag("name");
            avisos.addFirst("Encontramos \"" + nomeNoMapa + "\" no OpenStreetMap: a localização e o tipo de comida "
                    + "foram preenchidos com os dados de lá. Confira antes de salvar.");
            if (instagram == null) {
                avisos.add("O OpenStreetMap não tem o Instagram deste lugar: preencha se souber.");
            }
        } else {
            tipo = tipoPeloNome(nome);
            avisos.addFirst("Não achamos o estabelecimento no OpenStreetMap, só o endereço: o pino foi colocado nele. "
                    + "Confira a posição no mapa e o tipo de comida"
                    + (tipo == TipoComida.OUTRO ? "." : " (escolhido pelo nome)."));
        }

        Long jaCadastrado = existente(nome, nomeNoMapa, osmId, lat, lng);
        if (jaCadastrado != null) {
            avisos.addFirst("Este restaurante já está cadastrado no app.");
        }
        return new PesquisaRestauranteResponse(achado != null, nome, endereco, lat, lng, tipo, instagram,
                nomeNoMapa, osmId, osmId == null ? null : "https://www.openstreetmap.org/" + osmId,
                jaCadastrado, avisos);
    }

    /** O restaurante já existe? Mesmo lugar do OSM, ou nome parecido a menos de 300 m. */
    private Long existente(String nome, String nomeNoMapa, String osmId, double lat, double lng) {
        if (osmId != null) {
            Optional<Restaurante> mesmo = restaurantes.findByOsmId(osmId);
            if (mesmo.isPresent()) {
                return mesmo.get().getId();
            }
        }
        double dLat = Distancia.grausLatitude(0.3);
        double dLng = Distancia.grausLongitude(0.3, lat);
        return restaurantes.noRetangulo(lat - dLat, lat + dLat, lng - dLng, lng + dLng).stream()
                .filter(r -> Distancia.km(lat, lng, r.getLatitude(), r.getLongitude()) < 0.3)
                .filter(r -> semelhanca(nome, r.getNome()) >= 0.5
                        || nomeNoMapa != null && semelhanca(nomeNoMapa, r.getNome()) >= 0.5)
                .map(Restaurante::getId)
                .findFirst().orElse(null);
    }

    /** Dos lugares em volta do endereço, o de nome mais parecido (ou null se nenhum parece). */
    private static Elemento maisParecido(String nome, List<Elemento> lugares) {
        return lugares.stream()
                .filter(e -> e.latitude() != null && e.longitude() != null)
                .filter(e -> semelhanca(nome, e.tag("name")) >= 0.5)
                .max(Comparator.comparingDouble(e -> semelhanca(nome, e.tag("name"))))
                .orElse(null);
    }

    /**
     * Quanto dois nomes se parecem, de 0 a 1, comparando as palavras sem acento:
     * "Pizzaria Bella Napoli" x "Bella Napoli" = 1 (uma contém a outra).
     */
    static double semelhanca(String a, String b) {
        if (a == null || b == null) {
            return 0;
        }
        Set<String> pa = palavras(a);
        Set<String> pb = palavras(b);
        if (pa.isEmpty() || pb.isEmpty()) {
            return 0;
        }
        if (pa.containsAll(pb) || pb.containsAll(pa)) {
            return 1;
        }
        Set<String> comuns = new HashSet<>(pa);
        comuns.retainAll(pb);
        return (double) comuns.size() / Math.min(pa.size(), pb.size());
    }

    private static Set<String> palavras(String nome) {
        Set<String> p = new HashSet<>(Arrays.asList(ImportadorOsm.normalizar(nome).split("[^a-z0-9]+")));
        p.removeIf(s -> s.isBlank() || PALAVRAS_VAZIAS.contains(s));
        return p;
    }

    /** Converte um resultado do Nominatim para o mesmo formato do Overpass, para reaproveitar o ImportadorOsm. */
    private static Elemento paraElemento(Resultado r) {
        Map<String, String> tags = new HashMap<>(r.extratags() == null ? Map.of() : r.extratags());
        tags.put("amenity", r.tipo());
        tags.put("name", r.name());
        return new Elemento(r.osmTipo(), r.osmNumero(), r.latitude(), r.longitude(), null, tags);
    }

    /** Palavras do nome que entregam o tipo. A ordem importa: "Pizzaria e Choperia" é pizza. */
    private static final Map<Pattern, TipoComida> PISTAS_NO_NOME = new LinkedHashMap<>();

    static {
        pista("pizz", TipoComida.PIZZA);
        pista("sushi|japon|temaki|lamen|ramen|yakisoba|niguiri", TipoComida.JAPONESA);
        pista("burger|hamburg", TipoComida.HAMBURGUER);
        pista("churrasc|steak|grill|espeto|parrilla|costela", TipoComida.CHURRASCO);
        pista("cantina|trattoria|osteria|massas|italian", TipoComida.ITALIANA);
        pista("chines|china|wok|dim sum", TipoComida.CHINESA);
        pista("mexic|taco|burrito", TipoComida.MEXICANA);
        pista("arab|esfih|esfir|kebab|libanes|shawarma|kibe", TipoComida.ARABE);
        pista("peixe|frutos do mar|camar|seafood|ostra|pescado", TipoComida.FRUTOS_DO_MAR);
        pista("vegan|vegetarian|natural", TipoComida.VEGETARIANA);
        pista("sorvet|gelat|acai|doce|confeitaria|brigadeir|bolo|cake", TipoComida.DOCES);
        pista("cafe|cafeteria|coffee|padaria|panificadora", TipoComida.CAFETERIA);
        pista("lanch|hot ?dog|dog|sanduich|pastel|pastelaria", TipoComida.LANCHES);
        pista("\\bbar\\b|boteco|botequim|choperia|chopp|cervej|pub", TipoComida.BAR);
        pista("feijoada|mineir|nordestin|caseir|buffet|marmit|self service", TipoComida.BRASILEIRA);
    }

    private static void pista(String regex, TipoComida tipo) {
        PISTAS_NO_NOME.put(Pattern.compile(regex), tipo);
    }

    static TipoComida tipoPeloNome(String nome) {
        String n = ImportadorOsm.normalizar(nome);
        return PISTAS_NO_NOME.entrySet().stream()
                .filter(p -> p.getKey().matcher(n).find())
                .map(Map.Entry::getValue)
                .findFirst().orElse(TipoComida.OUTRO);
    }
}
