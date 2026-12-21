package app.lista.restaurantes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Envia os e-mails do app. O servidor de e-mail (SMTP) vem do .env (MAIL_HOST...).
 * Sem MAIL_HOST, nada é enviado: o link aparece no console da API, então dá para
 * testar em desenvolvimento sem configurar e-mail.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${spring.mail.host:}")
    private String host;

    @Value("${app.email.remetente}")
    private String remetente;

    @Value("${spring.mail.username:}")
    private String usuario;

    @Value("${spring.mail.password:}")
    private String senha;

    @Async
    public void enviarRedefinicaoSenha(String para, String nome, String link, long minutos) {
        String texto = """
                Olá, %s!

                Recebemos um pedido para trocar a senha da sua conta na Lista de Restaurantes.
                Para criar uma senha nova, abra o link abaixo (ele vale por %d minutos e só pode ser usado uma vez):

                %s

                Se não foi você, ignore este e-mail: sua senha continua a mesma.
                """.formatted(nome, minutos, link);

        // Configuração incompleta (ex.: falta a senha de app do Gmail): não tenta enviar
        if (!StringUtils.hasText(host) || !StringUtils.hasText(usuario) || !StringUtils.hasText(senha)) {
            // Só para desenvolvimento! Preencha MAIL_HOST, MAIL_USUARIO e MAIL_SENHA no .env.
            log.warn("E-mail não configurado por completo (MAIL_HOST/MAIL_USUARIO/MAIL_SENHA no .env): "
                    + "e-mail NÃO enviado. Link de troca de senha para {}: {}", para, link);
            return;
        }
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(remetente);
        msg.setTo(para);
        msg.setSubject("Trocar sua senha - Lista de Restaurantes");
        msg.setText(texto);
        try {
            mailSender.getObject().send(msg);
            log.info("E-mail de troca de senha enviado para {}", para);
        } catch (MailAuthenticationException e) {
            // O erro mais comum com o Gmail: usar a senha normal em vez da "senha de app"
            log.error("O Gmail recusou o login de {}. Use uma SENHA DE APP em MAIL_SENHA "
                    + "(https://myaccount.google.com/apppasswords), não a senha normal da conta.", usuario);
        } catch (MailException e) {
            log.error("Falha ao enviar e-mail para {}: {}", para, e.getMessage());
        }
    }
}
