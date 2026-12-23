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

    /** Quanto o nome precisa se parecer com o texto (0 a 1) para contar como "parecido". */
    public static final double SEMELHANCA_MINIMA = 0.4;

    /**
     * Busca pelo nome sem diferenciar maiúsculas nem acentos ("cafe" acha "Café"), e aceitando
     * pequenos erros de digitação ("bolsole" acha "Boussolé"). Usa as funções do PostgreSQL
     * criadas na migração V8: sem_acento (minúsculas e sem acento) e word_similarity (pg_trgm).
     */
    public static Specification<Restaurante> nomeContem(String texto) {
        return (root, query, cb) -> {
            var nome = cb.function("sem_acento", String.class, root.get("nome"));
            var busca = cb.function("sem_acento", String.class, cb.literal(texto));
            return cb.or(
                    // contém: posição do texto dentro do nome > 0 (strpos não tem curingas como o LIKE)
                    cb.greaterThan(cb.function("strpos", Integer.class, nome, busca), 0),
                    // ou se parece
                    cb.greaterThanOrEqualTo(cb.function("word_similarity", Double.class, busca, nome),
                            SEMELHANCA_MINIMA));
        };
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
}
