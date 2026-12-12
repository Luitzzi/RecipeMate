package de.example.backend.service;

import de.example.backend.entity.mail.MailEntity;
import de.example.backend.repository.MailRepository;
import de.example.backend.service.exception.mail.MailSendFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final MailDeliveryService mailDeliveryService;
    private final MailRepository mailRepository;
    private final ObjectMapper objectMapper;

    @Value("${mail.from}")
    private String from;

    @Async("mailTaskExecutor")
    public CompletableFuture<Void> sendTemplateMail(String to, String subject, String template, Map<String, Object> variables, Locale locale) {
        return sendTemplateMail(to, subject, template, variables, locale, Map.of());
    }

    @Async("mailTaskExecutor")
    public CompletableFuture<Void> sendTemplateMail(String to, String subject, String template, Map<String, Object> variables, Locale locale,
                                                    Map<String, InlineImage> inlineImages) {
        MailEntity mailEntity = createAuditRecord(to, subject, template, variables, locale);

        Context context = new Context(locale, variables);
        String html = templateEngine.process("mail/" + template, context);

        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            // Inline resources must be added after the text
            for (Map.Entry<String, InlineImage> inlineImage : inlineImages.entrySet()) {
                helper.addInline(inlineImage.getKey(),
                        new ByteArrayResource(inlineImage.getValue().data()), inlineImage.getValue().contentType());
            }
        } catch (MessagingException e) {
            markFailed(mailEntity, e);
            throw new MailSendFailedException(e);
        }

        try {
            mailDeliveryService.send(message);
        } catch (MailSendFailedException e) {
            markFailed(mailEntity, e);
            throw e;
        }

        markSent(mailEntity);
        return CompletableFuture.completedFuture(null);
    }

    private MailEntity createAuditRecord(String to, String subject, String template, Map<String, Object> variables, Locale locale) {
        MailEntity mailEntity = new MailEntity(to, subject, template, null, locale);

        try {
            mailEntity.setVariablesJson(objectMapper.writeValueAsString(variables));
        } catch (JacksonException e) {
            mailEntity.setStatus(MailEntity.MailStatus.FAILED);
            mailEntity.setError(e.getMessage());
            mailRepository.persist(mailEntity);
            throw new MailSendFailedException(e);
        }

        mailRepository.persist(mailEntity);
        return mailEntity;
    }

    private void markSent(MailEntity mailEntity) {
        mailEntity.setStatus(MailEntity.MailStatus.SENT);
        mailEntity.setSentAt(Instant.now());
        mailRepository.save(mailEntity);
    }

    private void markFailed(MailEntity mailEntity, Exception e) {
        mailEntity.setStatus(MailEntity.MailStatus.FAILED);
        // MailSendFailedException.getMessage() is always the fixed "Mail could not be sent.";
        // the actual diagnostic detail is in its cause.
        String detail = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
        mailEntity.setError(detail);
        mailRepository.save(mailEntity);
    }
}
