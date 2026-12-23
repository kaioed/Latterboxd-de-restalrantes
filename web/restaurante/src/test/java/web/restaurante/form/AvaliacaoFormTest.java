package web.restaurante.form;

import org.junit.jupiter.api.Test;
import web.restaurante.dto.StatusLista;

import static org.assertj.core.api.Assertions.assertThat;

class AvaliacaoFormTest {

    @Test
    void queroIrDescartaANotaQueSobrouDoJaFui() {
        // A pessoa clicou nas estrelas e depois mudou para "Quero ir": a API recusaria a nota
        AvaliacaoForm f = new AvaliacaoForm();
        f.setStatus(StatusLista.QUERO_IR);
        f.setNota(4);
        assertThat(f.paraInclusao(1L).nota()).isNull();
        assertThat(f.faltaNota()).isFalse();
    }

    @Test
    void jaFuiSemNotaEhErro() {
        AvaliacaoForm f = new AvaliacaoForm();
        f.setStatus(StatusLista.JA_FUI);
        assertThat(f.faltaNota()).isTrue();
        f.setNota(5);
        assertThat(f.paraAtualizacao().nota()).isEqualTo(5);
    }
}
