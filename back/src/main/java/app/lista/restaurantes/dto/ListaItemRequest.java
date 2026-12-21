package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.StatusLista;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Adicionar um restaurante à minha lista (POST /me/lista). */
public record ListaItemRequest(

        @NotNull(message = "O restaurante é obrigatório")
        Long restauranteId,

        @NotNull(message = "O status é obrigatório (JA_FUI ou QUERO_IR)")
        StatusLista status,

        @Min(value = 1, message = "A nota deve ser de 1 a 5")
        @Max(value = 5, message = "A nota deve ser de 1 a 5")
        Integer nota,

        @Size(max = 1000, message = "O comentário pode ter no máximo 1000 caracteres")
        String comentario,

        @PastOrPresent(message = "A data da visita não pode estar no futuro")
        LocalDate dataVisita
) {
}
