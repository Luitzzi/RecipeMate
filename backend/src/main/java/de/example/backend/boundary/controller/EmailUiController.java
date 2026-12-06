package de.example.backend.boundary.controller;

import de.example.backend.boundary.dto.mail.MailUiDTO;
import de.example.backend.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/mail")
public class EmailUiController {

    private final EmailService emailService;

    public EmailUiController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<String> sendTestEmail(@RequestBody @Valid MailUiDTO mailUiDTO) {
        emailService.sendTemplateMail(mailUiDTO.getTo(), mailUiDTO.getSubject(), "test-mail", Map.of("subject", mailUiDTO.getSubject(), "body", mailUiDTO.getBody()));
        return ResponseEntity.ok("E-Mail wurde erfolgreich an den Mailpit-Server gesendet!");
    }
}
