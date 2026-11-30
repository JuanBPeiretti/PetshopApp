package com.petshop.app.config;

import com.petshop.app.service.LogNotificationService;
import com.petshop.app.service.NotificationService;
import com.petshop.app.service.SmtpNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/** Elige el canal de emails: SMTP real si hay credenciales; si no, la casilla simulada (carpeta outbox). */
@Configuration
public class MailConfig {

    private static final Logger LOG = LoggerFactory.getLogger(MailConfig.class);
    private static final String TIMEOUT_MS = "10000";

    @Bean
    public NotificationService notificationService(@Value("${petshop.mail.host:smtp.gmail.com}") String host,
                                                   @Value("${petshop.mail.port:587}") int port,
                                                   @Value("${petshop.mail.username:}") String username,
                                                   @Value("${petshop.mail.password:}") String password,
                                                   @Value("${petshop.mail.from:}") String from,
                                                   @Value("${petshop.mail.starttls:true}") boolean starttls,
                                                   @Value("${petshop.mail.outbox-dir:outbox}") String outboxDir) {
        if (username.isBlank() || password.isBlank()) {
            LOG.warn("Sin MAIL_USERNAME y MAIL_PASSWORD: los emails no se envían, quedan en la carpeta {}", outboxDir);
            return new LogNotificationService(outboxDir);
        }
        return new SmtpNotificationService(sender(host.trim(), port, username.trim(), password.trim(), starttls),
                from.isBlank() ? username.trim() : from.trim());
    }

    static JavaMailSenderImpl sender(String host, int port, String username, String password, boolean starttls) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setUsername(username);
        sender.setPassword(password);
        sender.setDefaultEncoding("UTF-8");
        Properties props = sender.getJavaMailProperties();
        props.setProperty("mail.smtp.auth", "true");
        // Si se pide cifrado, es obligatorio: nunca se mandan las credenciales en texto plano
        props.setProperty("mail.smtp.starttls.enable", String.valueOf(starttls));
        props.setProperty("mail.smtp.starttls.required", String.valueOf(starttls));
        props.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        props.setProperty("mail.smtp.connectiontimeout", TIMEOUT_MS);
        props.setProperty("mail.smtp.timeout", TIMEOUT_MS);
        props.setProperty("mail.smtp.writetimeout", TIMEOUT_MS);
        return sender;
    }
}
