package web.restaurante.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import web.restaurante.dto.ListaItemAtualizacaoRequest;
import web.restaurante.dto.ListaItemRequest;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.StatusLista;

import java.time.LocalDate;

/** Formulário "Minha lista" na página do restaurante: Já fui / Quero ir, nota, data, comentário. */
@Data
public class AvaliacaoForm {

    /** Preenchido quando o restaurante já está na lista (então é edição, não inclusão). */
    private Long itemId;
    @NotNull(message = "Escolha \"Já fui\" ou \"Quero ir\"")
    private StatusLista status;

    @Min(value = 1, message = "A nota deve ser de 1 a 5")
    @Max(value = 5, message = "A nota deve ser de 1 a 5")
    private Integer nota;

    @Size(max = 1000, message = "O comentário pode ter no máximo 1000 caracteres")
    private String comentario;

    // O <input type="date"> envia "2026-12-14"; isto ensina o Spring a ler esse formato
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @PastOrPresent(message = "A data da visita não pode estar no futuro")
    private LocalDate dataVisita;

    /** Regra que depende de dois campos: "Já fui" exige nota. */
    public boolean faltaNota() {
        return jaFui() && nota == null;
    }

    public static AvaliacaoForm de(ListaItemResponse item) {
        AvaliacaoForm f = new AvaliacaoForm();
        if (item != null) {
            f.setItemId(item.id());
            f.setStatus(item.status());
            f.setNota(item.nota());
            f.setComentario(item.comentario());
            f.setDataVisita(item.dataVisita());
        }
        return f;
    }

    // A API recusa nota e data em "Quero ir"; se o usuário escolheu nota e depois mudou
    // para "Quero ir", descartamos esses campos aqui.
    private boolean jaFui() {
        return status == StatusLista.JA_FUI;
    }

    public ListaItemRequest paraInclusao(Long restauranteId) {
        return new ListaItemRequest(restauranteId, status, jaFui() ? nota : null, comentario,
                jaFui() ? dataVisita : null);
    }

    public ListaItemAtualizacaoRequest paraAtualizacao() {
        return new ListaItemAtualizacaoRequest(status, jaFui() ? nota : null, comentario,
                jaFui() ? dataVisita : null);
    }
}
