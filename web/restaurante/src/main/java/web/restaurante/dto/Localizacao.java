package web.restaurante.dto;

import java.io.Serializable;

/**
 * Onde o usuário está (coordenadas arredondadas pela API, ~1 km) e o raio de "perto de mim".
 * importando: a API acabou de começar a buscar os restaurantes desta região.
 */
public record Localizacao(String cidade, Double latitude, Double longitude, int raioKm, boolean importando)
        implements Serializable {
}
