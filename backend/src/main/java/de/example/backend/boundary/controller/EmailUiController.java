/**
 * Test Controller. For Email testing
 */

package de.example.backend.boundary.controller;

import de.example.backend.boundary.dto.mail.MailUiDTO;
import de.example.backend.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletionException;

@RestController
@RequestMapping("/api/mail")
public class EmailUiController {

    private final EmailService emailService;

    public EmailUiController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<String> sendTestEmail(@RequestBody @Valid MailUiDTO mailUiDTO) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("subject", mailUiDTO.getSubject());
        variables.put("body", mailUiDTO.getBody());
        try {
            emailService.sendTemplateMail(mailUiDTO.getTo(), mailUiDTO.getSubject(), "test-mail", variables, Locale.GERMAN).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw e;
        }
        return ResponseEntity.ok("E-Mail wurde erfolgreich an den Mailpit-Server gesendet!");
    }
}
