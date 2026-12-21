package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.StatusImportacao;
import app.lista.restaurantes.entity.ZonaImportacao;

import java.time.Instant;

/** Uma zona de importação, para o painel do admin. */
public record ZonaResponse(Long id, String cidade, Double latitude, Double longitude, int raioKm,
                           StatusImportacao status, int tentativas, int total, String erro,
                           Instant criadaEm, Instant importadaEm) {

    public static ZonaResponse de(ZonaImportacao z) {
        return new ZonaResponse(z.getId(), z.getCidade(), z.getLatitude(), z.getLongitude(), z.getRaioKm(),
                z.getStatus(), z.getTentativas(), z.getTotal(), z.getErro(), z.getCriadaEm(), z.getImportadaEm());
    }
}
