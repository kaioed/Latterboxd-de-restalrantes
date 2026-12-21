package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.Usuario;

/**
 * Onde o usuário está (coordenadas arredondadas) e o raio de "perto de mim".
 * importando: true quando acabamos de começar a popular a região dele.
 */
public record LocalizacaoResponse(String cidade, Double latitude, Double longitude, int raioKm, boolean importando) {

    public static LocalizacaoResponse de(Usuario u, int raioKm, boolean importando) {
        if (u == null || !u.temLocalizacao()) {
            return null;
        }
        return new LocalizacaoResponse(u.getCidade(), u.getLatitude(), u.getLongitude(), raioKm, importando);
    }
}
