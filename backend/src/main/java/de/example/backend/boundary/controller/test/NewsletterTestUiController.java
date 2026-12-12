package de.example.backend.boundary.controller.test;

import de.example.backend.service.NewsletterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test/newsletter")
@RequiredArgsConstructor
@Tag(name = "Newsletter Test")
public class NewsletterTestUiController {

    private final NewsletterService newsletterService;

    @PostMapping
    @Operation(summary = "Trigger newsletter send")
    public ResponseEntity<String> sendNewsletter() {
        newsletterService.sendWeeklyNewsletter();
        return ResponseEntity.ok("Newsletter wurde an alle User mit aktiviertem Newsletter versendet.");
    }
}
