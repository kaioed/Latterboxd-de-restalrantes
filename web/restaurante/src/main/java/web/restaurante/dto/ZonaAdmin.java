package web.restaurante.dto;

import java.time.Instant;

/** Uma região (círculo) importada do OpenStreetMap, para o painel do admin. */
public record ZonaAdmin(Long id, String cidade, Double latitude, Double longitude, int raioKm,
                        String status, int tentativas, int total, String erro,
                        Instant criadaEm, Instant importadaEm) {
}
