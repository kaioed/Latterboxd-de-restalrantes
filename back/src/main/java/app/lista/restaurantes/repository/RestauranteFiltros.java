package app.lista.restaurantes.repository;

import app.lista.restaurantes.entity.Restaurante;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.geo.Distancia;
import org.springframework.data.jpa.domain.Specification;

/**
 * Pedaços de filtro que podem ser combinados.
 * Cada método devolve uma condição WHERE; o service junta só as que foram pedidas.
 */
public final class RestauranteFiltros {

    private RestauranteFiltros() {
    }

    public static Specification<Restaurante> doTipo(TipoComida tipo) {
        return (root, query, cb) -> cb.equal(root.get("tipoComida"), tipo);
    }

    /** Busca parte do nome, sem diferenciar maiúsculas de minúsculas. */
    public static Specification<Restaurante> nomeContem(String texto) {
        String padrao = "%" + escaparLike(texto.toLowerCase()) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("nome")), padrao, '\\');
    }

    /**
     * Restaurantes no quadrado que envolve o círculo (centro + raio). É uma conta barata
     * que o banco faz com o índice de latitude/longitude; o service depois corta os cantos
     * do quadrado, ficando só com o círculo.
     */
    public static Specification<Restaurante> noQuadrado(double lat, double lng, double raioKm) {
        double dLat = Distancia.grausLatitude(raioKm);
        double dLng = Distancia.grausLongitude(raioKm, lat);
        return (root, query, cb) -> cb.and(
                cb.between(root.get("latitude"), lat - dLat, lat + dLat),
                cb.between(root.get("longitude"), lng - dLng, lng + dLng));
    }

    /** Impede que "%" e "_" digitados pelo usuário virem curingas do LIKE. */
    private static String escaparLike(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
