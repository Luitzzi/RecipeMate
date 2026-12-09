package de.example.backend.chat;

import de.example.backend.boundary.dto.chat.ChatImageUiDTO;
import de.example.backend.boundary.dto.chat.IncomingChatMessageUiDTO;
import de.example.backend.boundary.dto.chat.CurrentViewUiDTO;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class ChatRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void acceptsMessageWithoutImages() {
        IncomingChatMessageUiDTO request = request("Hello", 0);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void acceptsImagesWithoutMessage() {
        IncomingChatMessageUiDTO request = request(null, 1);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsRequestWithoutMessageAndImages() {
        IncomingChatMessageUiDTO request = request("  ", 0);

        assertThat(validator.validate(request)).hasSize(1);
    }

    @Test
    void rejectsTooManyImages() {
        IncomingChatMessageUiDTO request = request("Hello", IncomingChatMessageUiDTO.MAX_IMAGES + 1);

        assertThat(validator.validate(request)).hasSize(1);
    }

    @Test
    void rejectsTooLargeImage() {
        IncomingChatMessageUiDTO request = request("Hello", 1);
        request.getImages().getFirst().setData("a".repeat(ChatImageUiDTO.MAX_DATA_LENGTH + 1));

        assertThat(validator.validate(request)).hasSize(1);
    }

    private static IncomingChatMessageUiDTO request(String message, int imageCount) {
        ChatImageUiDTO image = new ChatImageUiDTO();
        image.setContentType("image/jpeg");
        image.setData("data");

        IncomingChatMessageUiDTO request = new IncomingChatMessageUiDTO();
        request.setMessage(message);
        request.setImages(Collections.nCopies(imageCount, image));
        CurrentViewUiDTO currentView = new CurrentViewUiDTO();
        currentView.setType(CurrentViewUiDTO.ViewType.GENERIC);
        request.setCurrentView(currentView);
        return request;
    }
}
