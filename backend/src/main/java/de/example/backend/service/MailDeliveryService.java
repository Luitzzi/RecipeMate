package de.example.backend.service;

import de.example.backend.service.exception.mail.MailSendFailedException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

/**
 * Isolated from EmailService so {@code @Retryable} runs through the Spring AOP proxy
 * (a self-invoked call within the same class would bypass it).
 */
@Service
@RequiredArgsConstructor
public class MailDeliveryService {

    private final JavaMailSender mailSender;

    @Retryable(retryFor = MailException.class,
            maxAttemptsExpression = "${mail.retry.max-attempts}",
            backoff = @Backoff(delayExpression = "${mail.retry.initial-delay-ms}",
                    multiplierExpression = "${mail.retry.multiplier}"))
    public void send(MimeMessage message) {
        mailSender.send(message);
    }

    @Recover
    public void recover(MailException e, MimeMessage message) {
        throw new MailSendFailedException(e);
    }
}
