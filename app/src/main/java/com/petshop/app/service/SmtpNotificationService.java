package com.petshop.app.service;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Envía por SMTP los mensajes con secretos (el código de recuperación). Se envían en segundo plano: así una falla o una
 * demora del correo no afecta la respuesta ni delata si el email existe. El cuerpo nunca va a los logs.
 * Los avisos comunes siguen siendo simulados (solo se registran).
 */
public class SmtpNotificationService implements NotificationService {

    private static final Logger LOG = LoggerFactory.getLogger("notificationLogger");
    private static final int MAX_QUEUED = 100;

    private final JavaMailSender mailSender;
    private final String from;
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(MAX_QUEUED), task -> {
                Thread thread = new Thread(task, "mail-sender");
                thread.setDaemon(true);
                return thread;
            });

    public SmtpNotificationService(JavaMailSender mailSender, String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void notify(String userEmail, String message) {
        LOG.info("[SIMULATED NOTIFICATION] to {} | {}", LogNotificationService.mask(userEmail), message);
    }

    @Override
    public void sendSecret(String userEmail, String subject, String secretBody) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(userEmail);
        mail.setSubject(subject);
        mail.setText(secretBody);
        try {
            executor.execute(() -> send(mail, userEmail, subject));
        } catch (RejectedExecutionException e) {
            LOG.error("[EMAIL] Envío no aceptado (cola llena o apagado): no se envió a {} | {}",
                    LogNotificationService.mask(userEmail), subject);
        }
    }

    private void send(SimpleMailMessage mail, String userEmail, String subject) {
        String to = LogNotificationService.mask(userEmail);
        try {
            mailSender.send(mail);
            LOG.info("[EMAIL] Enviado a {} | {}", to, subject);
        } catch (MailAuthenticationException e) {
            LOG.error("[EMAIL] El servidor de correo rechazó MAIL_USERNAME o MAIL_PASSWORD: no se envió a {} | {}", to, subject);
        } catch (MailException e) {
            // Sin la excepción completa: su texto puede incluir el email del destinatario
            LOG.error("[EMAIL] No se pudo enviar a {} | {} ({}, causa: {})", to, subject,
                    e.getClass().getSimpleName(), e.getMostSpecificCause().getClass().getSimpleName());
        }
    }

    /** Al apagar, deja unos segundos para terminar los envíos en curso. */
    @PreDestroy
    public void shutdown() throws InterruptedException {
        executor.shutdown();
        if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }
    }
}
