package app.lista.restaurantes.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga o @Async e o @Scheduled. @Async: métodos marcados com ele rodam em outra thread.
 * Usamos no envio de e-mail, para a resposta não esperar o servidor de e-mail
 * (e para o tempo de resposta não revelar se o e-mail tem conta ou não).
 */
@Configuration
@EnableAsync
@EnableScheduling // liga o @Scheduled (nova tentativa de importação a cada 30 min)
public class AsyncConfig {
}
