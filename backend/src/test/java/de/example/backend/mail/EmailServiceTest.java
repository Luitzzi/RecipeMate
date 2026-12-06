package de.example.backend.mail;

import de.example.backend.entity.mail.MailEntity;
import de.example.backend.repository.MailRepository;
import de.example.backend.service.EmailService;
import de.example.backend.service.MailDeliveryService;
import de.example.backend.service.exception.mail.MailSendFailedException;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

// No @Transactional: sendTemplateMail runs @Async on a different thread, so its writes
// are not covered by a transaction bound to this test thread. Clean up manually instead.
@SpringBootTest
class EmailServiceTest {

    @Autowired
    private EmailService emailService;

    @Autowired
    private MailRepository mailRepository;

    @MockitoBean
    private MailDeliveryService mailDeliveryService;

    @AfterEach
    void cleanUpMailHistory() {
        mailRepository.deleteAll();
    }

    @Test
    void sendTemplateMail_rendersTemplateAndDelegatesToDelivery() throws ExecutionException, InterruptedException {
        CompletableFuture<Void> result = emailService.sendTemplateMail(
                "someone@example.com", "Hallo", "test-mail",
                Map.of("subject", "Hallo", "body", "Testinhalt"), Locale.GERMAN);

        result.get();

        verify(mailDeliveryService).send(argThat(message -> containsRenderedBody(message, "Testinhalt")));

        List<MailEntity> history = mailRepository.findAll();
        assertThat(history).hasSize(1);
        MailEntity mailEntity = history.get(0);
        assertThat(mailEntity.getStatus()).isEqualTo(MailEntity.MailStatus.SENT);
        assertThat(mailEntity.getSentAt()).isNotNull();
        assertThat(mailEntity.getRecipient()).isEqualTo("someone@example.com");
        assertThat(mailEntity.getVariablesJson()).contains("Testinhalt");
    }

    @Test
    void sendTemplateMail_propagatesDeliveryFailureThroughTheFutureAndRecordsIt() {
        doThrow(new MailSendFailedException(new RuntimeException("smtp down")))
                .when(mailDeliveryService).send(any(MimeMessage.class));

        CompletableFuture<Void> result = emailService.sendTemplateMail(
                "someone@example.com", "Hallo", "test-mail",
                Map.of("subject", "Hallo", "body", "Testinhalt"), Locale.GERMAN);

        assertThatThrownBy(result::get)
                .hasCauseInstanceOf(MailSendFailedException.class);

        List<MailEntity> history = mailRepository.findAll();
        assertThat(history).hasSize(1);
        MailEntity mailEntity = history.get(0);
        assertThat(mailEntity.getStatus()).isEqualTo(MailEntity.MailStatus.FAILED);
        assertThat(mailEntity.getError()).contains("smtp down");
    }

    private boolean containsRenderedBody(MimeMessage message, String expectedBody) {
        try {
            assertThat(extractText(message)).contains(expectedBody);
            return true;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // MimeMessageHelper(multipart=true) nests the html part arbitrarily deep; walk down to the first text part.
    private String extractText(Part part) throws Exception {
        Object content = part.getContent();
        if (content instanceof String text) {
            return text;
        }
        if (content instanceof MimeMultipart multipart) {
            return extractText(multipart.getBodyPart(0));
        }
        throw new IllegalStateException("Unexpected mail content type: " + content.getClass());
    }
}
