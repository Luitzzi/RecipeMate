package de.example.backend.service.chat.tool;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.tool.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;
import de.example.backend.boundary.dto.recipe.ai.RecipeAiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeValidationAiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.EmailService;
import de.example.backend.service.RecipeService;
import de.example.backend.service.UserService;
import de.example.backend.service.chat.ChatResponseUtils;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecipeTools {

    static final BeanOutputConverter<RecipeValidationAiDTO> VALIDATION_CONVERTER = new BeanOutputConverter<>(
            RecipeValidationAiDTO.class);
    static final String CREATED_MAIL_SUBJECT = "Mate hat dein Rezept erstellt";
    static final String CREATED_MAIL_TEMPLATE = "mate-recipe-created";

    private final ChatClient validatorChatClient;
    private final Validator validator;
    private final JsonMapper jsonMapper;

    private final RecipeService recipeService;
    private final UserService userService;
    private final EmailService emailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Tool(name = "create-recipe", description = "Creates a recipe based on the given input, and returns the ID of the created recipe.")
    public Long createRecipe(RecipeAiDTO recipe) {
        // * Schema check (JSON Schema)
        Set<ConstraintViolation<RecipeAiDTO>> violations = validator.validate(recipe);
        if (!violations.isEmpty()) {
            String errors = violations.stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .collect(Collectors.joining(", "));
            log.warn("AI-created recipe failed schema validation: {}", errors);
            throw new IllegalArgumentException("Recipe schema validation failed: " + errors);
        }

        String recipeJson = jsonMapper.writeValueAsString(recipe);

        // * Semantic check (validator Agent)
        ChatResponse response = validatorChatClient
                .prompt()
                .user(recipeJson)
                .call()
                .chatResponse();
        RecipeValidationAiDTO validationResult = VALIDATION_CONVERTER.convert(ChatResponseUtils.firstText(response));
        if (validationResult.getFindings().size() > 0) {
            String errors = String.join(", ", validationResult.getFindings());
            log.warn("AI-created recipe failed semantic validation: {}", errors);
            throw new IllegalArgumentException("Recipe semantic validation failed: " + errors);
        }

        // * Create the recipe in the database
        UserEntity owner = userService.getCurrentUser();
        Long recipeId = recipeService.createFromAi(recipe, owner);
        sendCreatedMail(owner, recipe.getTitle(), recipeId);
        return recipeId;
    }

    /**
     * Notifies the owner that the recipe is ready. The mail is sent async, a failure does not fail the tool call.
     */
    private void sendCreatedMail(UserEntity owner, String title, Long recipeId) {
        if (owner.getEmail() == null) {
            return;
        }
        try {
            emailService.sendTemplateMail(owner.getEmail(), CREATED_MAIL_SUBJECT, CREATED_MAIL_TEMPLATE,
                    Map.of("title", title, "recipeUrl", frontendUrl + "/recipe/" + recipeId),
                    Locale.GERMAN);
        } catch (RuntimeException e) {
            log.error("Could not send recipe created mail for recipe {}", recipeId, e);
        }
    }

    @Tool(name = "get-recipe", description = "Retrieves a recipe by its ID.")
    public RecipeAiDTO getRecipe(Long recipeId) {
        UserEntity owner = userService.getCurrentUser();
        return recipeService.getForAi(recipeId, owner)
                .orElseThrow(() -> new IllegalArgumentException("Recipe not found"));
    }
}
