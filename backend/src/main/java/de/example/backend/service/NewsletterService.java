package de.example.backend.service;

import de.example.backend.boundary.dto.recipe.ui.RecipeUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.UserRepository;
import de.example.backend.service.image_storage.ImageStorageService;
import de.example.backend.service.mapper.NewsletterMailMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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
    private final RecipeService recipeService;
    private final NewsletterMailMapper newsletterMailMapper;
    private final EmailService emailService;
    private final ImageStorageService imageStorageService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    /**
     * Sends every user with an enabled newsletter a random public recipe.
     * Runs every Monday at 8 am, without a transaction so no DB connection is held while the mails are queued.
     * A failure for one user does not stop the others.
     */
    @Scheduled(cron = "0 0 8 * * MON", zone = "Europe/Berlin")
    public void sendWeeklyNewsletter() {
        List<UserEntity> recipients = userRepository.findAllByNewsletterEnabledTrueAndEmailIsNotNull();
        log.info("Newsletter: Sending to {} users", recipients.size());

        for (UserEntity user : recipients) {
            try {
                Optional<RecipeUiDTO> recipe = recipeService.getRandomPublic();
                if (recipe.isEmpty()) {
                    log.warn("Newsletter: No public recipe available, nothing sent");
                    return;
                }
                // The mail is sent async, a delivery failure is recorded in the mail history.
                RecipeUiDTO recipeDto = recipe.get();
                Optional<InlineImage> image = findImage(recipeDto);
                emailService.sendTemplateMail(user.getEmail(), SUBJECT, TEMPLATE,
                        newsletterMailMapper.toVariables(recipeDto, image.isPresent(),
                                frontendUrl + "/recipe/" + recipeDto.getId(), frontendUrl + "/profile"),
                        Locale.GERMAN,
                        image.map(inline -> Map.of(NewsletterMailMapper.IMAGE_CONTENT_ID, inline)).orElse(Map.of()));
            } catch (RuntimeException e) {
                log.error("Newsletter: Could not send to user {}", user.getId(), e);
            }
        }
    }

    /**
     * The first image of the recipe. A recipe without an image, or an image that cannot be loaded,
     * does not prevent the mail, it is sent without an image.
     */
    private Optional<InlineImage> findImage(RecipeUiDTO recipe) {
        if (recipe.getImageKeys().isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(imageStorageService.loadPublicImage(recipe.getImageKeys().getFirst()));
        } catch (RuntimeException e) {
            log.warn("Newsletter: No image for recipe {}", recipe.getId(), e);
            return Optional.empty();
        }
    }
}
