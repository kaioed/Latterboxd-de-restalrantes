package app.lista.restaurantes.geo;

/** Contas com coordenadas (latitude/longitude em graus). */
public final class Distancia {

    private static final double RAIO_TERRA_KM = 6371.0;

    private Distancia() {
    }

    /** Distância em km entre dois pontos, pela fórmula de Haversine (considera a Terra redonda). */
    public static double km(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * RAIO_TERRA_KM * Math.asin(Math.sqrt(a));
    }

    /** Quantos graus de latitude cabem em "km" (1 grau ≈ 111 km). */
    public static double grausLatitude(double km) {
        return km / 111.0;
    }

    /** Quantos graus de longitude cabem em "km" nesta latitude (encolhe perto dos polos). */
    public static double grausLongitude(double km, double latitude) {
        return km / (111.0 * Math.cos(Math.toRadians(latitude)));
    }

    /** Arredonda para 2 casas (~1 km): guardamos a região do usuário, não o endereço dele. */
    public static double arredondar(double grau) {
        return Math.round(grau * 100.0) / 100.0;
    }
}
