package web.restaurante.config;

import org.springframework.stereotype.Component;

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

    /** Usado no max do <input type="date">: não deixa escolher data futura. */
    public String hoje() {
        return LocalDate.now().toString();
    }
}
