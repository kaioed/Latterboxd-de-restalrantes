package app.lista.restaurantes.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Freio contra quem tenta adivinhar senhas: depois de MAXIMO erros na mesma conta dentro
 * da JANELA, o login dessa conta fica bloqueado até a janela passar.
 *
 * A chave é a conta (e-mail), não o IP: o site Thymeleaf chama a API pelo próprio servidor,
 * então para a API todos os usuários vêm do mesmo IP. Bloquear por IP travaria todo mundo.
 *
 * Fica na memória: reiniciar a API zera a contagem. Para um único servidor é suficiente;
 * com vários servidores, isto teria que ir para um lugar compartilhado (ex.: Redis).
 */
@Component
public class LimiteTentativas {

    static final int MAXIMO = 5;
    static final Duration JANELA = Duration.ofMinutes(15);
    /** Acima disso, limpa as entradas vencidas (o mapa não cresce sem limite). */
    private static final int LIMPAR_ACIMA_DE = 10_000;

    private record Contagem(int erros, Instant inicio) {
    }

    private final Map<String, Contagem> contagens = new ConcurrentHashMap<>();
    private final Clock relogio;

    public LimiteTentativas() {
        this(Clock.systemUTC());
    }

    LimiteTentativas(Clock relogio) { // os testes passam um relógio controlado
        this.relogio = relogio;
    }

    /** Minutos que faltam para liberar, ou 0 se a conta pode tentar. */
    public long minutosBloqueado(String chave) {
        Contagem c = contagens.get(chave);
        if (c == null || c.erros() < MAXIMO) {
            return 0;
        }
        Duration falta = Duration.between(relogio.instant(), c.inicio().plus(JANELA));
        if (falta.isNegative() || falta.isZero()) {
            contagens.remove(chave, c);
            return 0;
        }
        return Math.max(1, (falta.toSeconds() + 59) / 60); // arredonda para cima
    }

    public void registrarErro(String chave) {
        Instant agora = relogio.instant();
        contagens.compute(chave, (k, c) -> c == null || c.inicio().plus(JANELA).isBefore(agora)
                ? new Contagem(1, agora)
                : new Contagem(c.erros() + 1, c.inicio()));
        if (contagens.size() > LIMPAR_ACIMA_DE) {
            contagens.entrySet().removeIf(e -> e.getValue().inicio().plus(JANELA).isBefore(agora));
        }
    }

    /** Acertou a senha: esquece os erros anteriores. */
    public void limpar(String chave) {
        contagens.remove(chave);
    }
}
