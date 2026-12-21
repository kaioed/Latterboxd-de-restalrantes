package app.lista.restaurantes.dto;

import app.lista.restaurantes.entity.StatusLista;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Editar um item (PUT /me/lista/{id}). O restaurante não muda; para trocar,
 * apaga-se o item e cria-se outro. Ex.: passar de QUERO_IR para JA_FUI com nota 5.
 */
public record ListaItemAtualizacaoRequest(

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
