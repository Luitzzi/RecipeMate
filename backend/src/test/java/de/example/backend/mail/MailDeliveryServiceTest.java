package de.example.backend.mail;

import de.example.backend.service.MailDeliveryService;
import de.example.backend.service.exception.mail.MailSendFailedException;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

// Short retry delay keeps this test fast; the real backoff values live in application.properties.
@SpringBootTest
@TestPropertySource(properties = "mail.retry.initial-delay-ms=10")
class MailDeliveryServiceTest {

    @Autowired
    private MailDeliveryService mailDeliveryService;

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void send_recoversAfterTransientFailures() {
        MimeMessage message = someMimeMessage();
        doThrow(new MailSendException("temporary"))
                .doThrow(new MailSendException("temporary"))
                .doNothing()
                .when(mailSender).send(any(MimeMessage.class));

        mailDeliveryService.send(message);

        verify(mailSender, times(3)).send(message);
    }

    @Test
    void send_throwsMailSendFailedExceptionAfterExhaustingRetries() {
        MimeMessage message = someMimeMessage();
        doThrow(new MailSendException("permanently down"))
                .when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> mailDeliveryService.send(message))
                .isInstanceOf(MailSendFailedException.class);

        verify(mailSender, times(3)).send(message);
    }

    private MimeMessage someMimeMessage() {
        return new MimeMessage((jakarta.mail.Session) null);
    }
}
