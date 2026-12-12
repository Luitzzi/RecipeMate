package de.example.backend.service;

import de.example.backend.entity.recipe.RecipeEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.query.RecipeQueries;
import de.example.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsletterService {

    static final String SUBJECT = "Dein Rezept der Woche";
    static final String TEMPLATE = "newsletter-recipe";

    private final UserRepository userRepository;
    private final RecipeQueries recipeQueries;
    private final EmailService emailService;

    @Scheduled(cron = "0 0 8 * * MON", zone = "Europe/Berlin")
    public void sendWeeklyNewsletter() {
        List<UserEntity> recipients = userRepository.findAllByNewsletterEnabledTrueAndEmailIsNotNull();
        log.info("Newsletter: Sending to {} users", recipients.size());

        for (UserEntity user : recipients) {
            try {
                Optional<RecipeEntity> recipe = recipeQueries.findRandomPublic();
                if (recipe.isEmpty()) {
                    log.warn("Newsletter: No public recipe available, nothing sent");
                    return;
                }
                // The mail is sent async, a delivery failure is recorded in the mail history.
                emailService.sendTemplateMail(user.getEmail(), SUBJECT, TEMPLATE,
                        toVariables(recipe.get()), Locale.GERMAN);
            } catch (RuntimeException e) {
                log.error("Newsletter: Could not send to user {}", user.getId(), e);
            }
        }
    }

    private Map<String, Object> toVariables(RecipeEntity recipe) {
        return Map.of(
                "title", recipe.getTitle(),
                "description", recipe.getDescription(),
                "cookTimeInMinutes", recipe.getCookTimeInMinutes(),
                "difficulty", recipe.getDifficulty());
    }
}
