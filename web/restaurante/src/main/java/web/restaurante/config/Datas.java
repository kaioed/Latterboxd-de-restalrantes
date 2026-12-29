package web.restaurante.config;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Formata datas para as páginas. No Thymeleaf: ${@datas.formatar(r.criadoEm)} */
@Component("datas")
public class Datas {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public String formatar(Instant instante) {
        return instante == null ? "" : FORMATO.format(instante.atZone(ZoneId.systemDefault()));
    }

    public String formatar(LocalDate data) {
        return data == null ? "" : FORMATO.format(data);
    }

    /** Quanto tempo faz, para comentários: "agora", "há 5 min", "há 3 h", "há 2 dias"; depois de uma semana, a data. */
    public String relativo(Instant instante) {
        if (instante == null) {
            return "";
        }
        Duration passou = Duration.between(instante, Instant.now());
        long minutos = Math.max(0, passou.toMinutes());
        if (minutos < 1) {
            return "agora";
        }
        if (minutos < 60) {
            return "há " + minutos + " min";
        }
        if (minutos < 24 * 60) {
            return "há " + minutos / 60 + " h";
        }
        long dias = minutos / (24 * 60);
        if (dias < 7) {
            return dias == 1 ? "ontem" : "há " + dias + " dias";
        }
        return formatar(instante);
    }

    /** Usado no max do <input type="date">: não deixa escolher data futura. */
    public String hoje() {
        return LocalDate.now().toString();
    }
}
