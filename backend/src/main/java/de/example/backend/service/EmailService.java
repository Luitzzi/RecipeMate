package de.example.backend.service;

import de.example.backend.service.exception.mail.MailSendFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final MailDeliveryService mailDeliveryService;

    @Async("mailTaskExecutor")
    public CompletableFuture<Void> sendTemplateMail(String to, String subject, String template, Map<String, Object> variables, Locale locale) {
        Context context = new Context(locale, variables);
        String html = templateEngine.process("mail/" + template, context);

        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
        } catch (MessagingException e) {
            throw new MailSendFailedException(e);
        }

        mailDeliveryService.send(message);
        return CompletableFuture.completedFuture(null);
    }
}
