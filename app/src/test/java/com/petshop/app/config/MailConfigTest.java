package com.petshop.app.config;

import com.petshop.app.service.LogNotificationService;
import com.petshop.app.service.NotificationService;
import com.petshop.app.service.SmtpNotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static org.assertj.core.api.Assertions.assertThat;

class MailConfigTest {

    private static NotificationService service(String username, String password) {
        return new MailConfig().notificationService("smtp.example.test", 587, username, password, "", true, "outbox");
    }

    @Test
    void withoutCredentialsItKeepsTheSimulatedMailbox() {
        assertThat(service("", "")).isInstanceOf(LogNotificationService.class);
        assertThat(service("tienda@example.test", " ")).isInstanceOf(LogNotificationService.class);
        assertThat(service("", "clave")).isInstanceOf(LogNotificationService.class);
    }

    @Test
    void withCredentialsItSendsRealEmails() {
        assertThat(service("tienda@example.test", "clave")).isInstanceOf(SmtpNotificationService.class);
    }

    @Test
    void encryptionIsMandatoryWhenEnabled() {
        JavaMailSenderImpl sender = MailConfig.sender("smtp.example.test", 587, "u", "p", true);

        assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.starttls.required")).isEqualTo("true");
        assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.auth")).isEqualTo("true");
        assertThat(sender.getJavaMailProperties().getProperty("mail.smtp.timeout")).isEqualTo("10000");
    }
}
