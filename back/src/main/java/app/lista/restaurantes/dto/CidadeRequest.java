package app.lista.restaurantes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Para quem não quer (ou não consegue) usar a localização do navegador. */
public record CidadeRequest(

        @NotBlank(message = "Digite a cidade")
        @Size(max = 100, message = "Nome de cidade muito longo")
        String cidade,

        @NotBlank(message = "Escolha o estado")
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "Estado inválido")
        String uf
) {
}
