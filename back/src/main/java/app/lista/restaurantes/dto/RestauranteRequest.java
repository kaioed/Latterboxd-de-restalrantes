package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.TipoComida;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados que o cliente envia para criar ou editar um restaurante.
 * As anotações são verificadas automaticamente por causa do @Valid no controller.
 */
public record RestauranteRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome pode ter no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "O endereço é obrigatório")
        @Size(max = 255, message = "O endereço pode ter no máximo 255 caracteres")
        String endereco,

        @NotNull(message = "A latitude é obrigatória")
        @DecimalMin(value = "-90.0", message = "Latitude deve estar entre -90 e 90")
        @DecimalMax(value = "90.0", message = "Latitude deve estar entre -90 e 90")
        Double latitude,

        @NotNull(message = "A longitude é obrigatória")
        @DecimalMin(value = "-180.0", message = "Longitude deve estar entre -180 e 180")
        @DecimalMax(value = "180.0", message = "Longitude deve estar entre -180 e 180")
        Double longitude,

        @NotNull(message = "O tipo de comida é obrigatório")
        TipoComida tipoComida,

        /** Aceita "usuario", "@usuario" ou um link do Instagram; o service limpa. */
        @Size(max = 100, message = "Instagram muito longo")
        String instagram,

        /**
         * Opcional: o lugar do OpenStreetMap de onde vieram os dados ("node/123"), quando o admin
         * cadastra a partir da pesquisa. Evita que a importação automática traga o mesmo lugar de novo.
         * Só é usado ao criar.
         */
        @Pattern(regexp = "(node|way|relation)/\\d{1,19}", message = "Identificador do OpenStreetMap inválido")
        String osmId
) {
}
