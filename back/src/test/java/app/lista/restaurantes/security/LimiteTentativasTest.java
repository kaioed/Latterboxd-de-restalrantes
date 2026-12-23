package app.lista.restaurantes.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LimiteTentativasTest {

    /** Relógio que só anda quando o teste manda. */
    static class RelogioDeTeste extends Clock {
        Instant agora = Instant.parse("2026-01-01T12:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora;
        }
    }

    private final RelogioDeTeste relogio = new RelogioDeTeste();
    private final LimiteTentativas limite = new LimiteTentativas(relogio);

    @Test
    void bloqueiaDepoisDoMaximoDeErros() {
        for (int i = 1; i < LimiteTentativas.MAXIMO; i++) {
            limite.registrarErro("a@a.com");
        }
        assertThat(limite.minutosBloqueado("a@a.com")).isZero();

        limite.registrarErro("a@a.com");
        assertThat(limite.minutosBloqueado("a@a.com")).isEqualTo(15);
        assertThat(limite.minutosBloqueado("outra@a.com")).as("outra conta não é afetada").isZero();
    }

    @Test
    void liberaQuandoAJanelaPassa() {
        for (int i = 0; i < LimiteTentativas.MAXIMO; i++) {
            limite.registrarErro("a@a.com");
        }
        relogio.agora = relogio.agora.plus(Duration.ofMinutes(14));
        assertThat(limite.minutosBloqueado("a@a.com")).isEqualTo(1);

        relogio.agora = relogio.agora.plus(Duration.ofMinutes(1));
        assertThat(limite.minutosBloqueado("a@a.com")).isZero();
    }

    @Test
    void acertarASenhaZeraOsErros() {
        for (int i = 0; i < LimiteTentativas.MAXIMO - 1; i++) {
            limite.registrarErro("a@a.com");
        }
        limite.limpar("a@a.com");
        limite.registrarErro("a@a.com");
        assertThat(limite.minutosBloqueado("a@a.com")).isZero();
    }
}
