package com.petshop.app.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SmtpNotificationServiceTest {

    private static final String TO = "ficticio@example.test";
    private static final String BODY = "Tu código es: SECRETO-123";

    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final SmtpNotificationService service = new SmtpNotificationService(sender, "tienda@example.test");
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger("notificationLogger");

    @BeforeEach
    void captureLogs() {
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        logger.detachAppender(logs);
    }

    private String sendAndWait() throws InterruptedException {
        service.sendSecret(TO, "Recuperación de contraseña", BODY);
        service.shutdown(); // espera a que termine el envío en segundo plano
        return logs.list.toString();
    }

    @Test
    void sendsTheSecretByEmailToItsOwnerAndKeepsItOutOfTheLogs() throws Exception {
        String output = sendAndWait();

        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly(TO);
        assertThat(mail.getValue().getFrom()).isEqualTo("tienda@example.test");
        assertThat(mail.getValue().getSubject()).isEqualTo("Recuperación de contraseña");
        assertThat(mail.getValue().getText()).isEqualTo(BODY);
        assertThat(output).contains("Enviado a f***@example.test").doesNotContain("SECRETO-123").doesNotContain(TO);
    }

    @Test
    void aFailedDeliveryIsLoggedWithoutBreakingTheRequestOrLeakingData() throws Exception {
        doThrow(new MailSendException("rechazado " + TO + " " + BODY)).when(sender).send(any(SimpleMailMessage.class));

        assertThat(sendAndWait()).contains("No se pudo enviar").doesNotContain("SECRETO-123").doesNotContain(TO);
    }

    @Test
    void wrongCredentialsAreExplainedInTheLog() throws Exception {
        doThrow(new MailAuthenticationException("535 " + TO)).when(sender).send(any(SimpleMailMessage.class));

        assertThat(sendAndWait()).contains("MAIL_PASSWORD").doesNotContain(TO);
    }

    @Test
    void messagesAfterShutdownAreRejectedWithoutFailing() throws Exception {
        service.shutdown();

        assertThat(sendAndWait()).contains("Envío no aceptado");
        verify(sender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void plainNotificationsAreOnlyLogged() {
        service.notify(TO, "Bienvenido");

        assertThat(logs.list.toString()).contains("Bienvenido").doesNotContain(TO);
        verify(sender, never()).send(any(SimpleMailMessage.class));
    }
}
