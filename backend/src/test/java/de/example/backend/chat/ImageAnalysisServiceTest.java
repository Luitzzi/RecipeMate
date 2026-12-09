package de.example.backend.chat;

import de.example.backend.boundary.dto.chat.ChatImageUiDTO;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.image.ImageEntity.ImageUploadStatus;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.ImageRepository;
import de.example.backend.service.chat.image_analysis.ImageAnalysisResult;
import de.example.backend.service.chat.image_analysis.ImageAnalysisService;
import de.example.backend.service.chat.image_analysis.ImageProcessing;
import de.example.backend.service.exception.image.InvalidImageException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
class ImageAnalysisServiceTest {

    private static final String ANALYSIS_WITH_SUB_IMAGE = """
            {
              "containsRecipe": true,
              "analysis": "# Pancakes",
              "subImages": [
                { "description": "finished dish", "left": 100, "top": 50, "right": 300, "bottom": 250 }
              ]
            }
            """;

    @Autowired
    private ImageAnalysisService imageAnalysisService;

    @Autowired
    private ImageRepository imageRepository;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private S3Client s3Client;

    @MockitoBean
    private ChatModel chatModel;

    private UserEntity owner;

    @BeforeEach
    void setUp() {
        owner = new UserEntity(UUID.randomUUID());
        entityManager.persist(owner);
        // The ChatClient merges its default options into the options of the model
        when(chatModel.getOptions()).thenReturn(AnthropicChatOptions.builder().build());
    }

    @Test
    void analyse_returnsMarkdownAndStoresSubImages() {
        answerWith(ANALYSIS_WITH_SUB_IMAGE);

        List<ImageAnalysisResult> results = imageAnalysisService.analyseImages(List.of(image(400, 300)), owner);

        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.isContainsRecipe()).isTrue();
            assertThat(result.getAnalysis()).isEqualTo("# Pancakes");
            assertThat(result.getSubImages()).singleElement().satisfies(subImage -> {
                assertThat(subImage.getDescription()).isEqualTo("finished dish");
                assertThat(subImage.getKey()).startsWith("users/%s/".formatted(owner.getId()));
                assertThat(imageRepository.findAllByKeyInAndCreatedByAndStatus(
                        List.of(subImage.getKey()), owner, ImageUploadStatus.RESERVED))
                        .extracting(ImageEntity::getKey)
                        .containsExactly(subImage.getKey());
            });
        });
        verify(s3Client, times(1)).putObject(any(Consumer.class), any(RequestBody.class));
    }

    @Test
    void analyse_analysesEachImage() {
        answerWith(ANALYSIS_WITH_SUB_IMAGE);

        List<ImageAnalysisResult> results = imageAnalysisService.analyseImages(
                List.of(image(400, 300), image(400, 300)), owner);

        assertThat(results).hasSize(2);
        verify(chatModel, times(2)).call(any(Prompt.class));
    }

    @Test
    void analyse_sendsImageSizeOfDownscaledImage() {
        answerWith(ANALYSIS_WITH_SUB_IMAGE);

        imageAnalysisService.analyseImages(List.of(image(3136, 1000)), owner);

        ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel).call(prompt.capture());
        assertThat(prompt.getValue().getUserMessage().getText()).contains("1568 x 500 pixels");
        assertThat(prompt.getValue().getUserMessage().getMedia()).hasSize(1);
        assertThat(prompt.getValue().getOptions().getModel()).isEqualTo("claude-sonnet-5-5");
    }

    @Test
    void analyse_skipsInvalidSubImages() {
        answerWith("""
                {
                  "containsRecipe": true,
                  "analysis": "# Pancakes",
                  "subImages": [
                    { "description": "inverted", "left": 300, "top": 50, "right": 100, "bottom": 250 }
                  ]
                }
                """);

        List<ImageAnalysisResult> results = imageAnalysisService.analyseImages(List.of(image(400, 300)), owner);

        assertThat(results.getFirst().getSubImages()).isEmpty();
        verify(s3Client, never()).putObject(any(Consumer.class), any(RequestBody.class));
    }

    @Test
    void analyse_rejectsDisallowedContentType() {
        ChatImageUiDTO image = image(400, 300);
        image.setContentType("image/gif");

        assertThatThrownBy(() -> imageAnalysisService.analyseImages(List.of(image), owner))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("image/gif");
        verify(chatModel, never()).call(any(Prompt.class));
    }

    @Test
    void analyse_rejectsInvalidBase64() {
        ChatImageUiDTO image = image(400, 300);
        image.setData("no base64!");

        assertThatThrownBy(() -> imageAnalysisService.analyseImages(List.of(image), owner))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void analyse_rejectsAllImagesIfOneIsInvalid() {
        ChatImageUiDTO invalid = image(400, 300);
        invalid.setData(Base64.getEncoder().encodeToString("no image".getBytes(StandardCharsets.UTF_8)));

        assertThatThrownBy(() -> imageAnalysisService.analyseImages(List.of(image(400, 300), invalid), owner))
                .isInstanceOf(InvalidImageException.class);
        verify(chatModel, never()).call(any(Prompt.class));
    }

    @Test
    void analyse_propagatesErrorOfModelCall() {
        // The exception handler relies on the original exception of the AI service
        when(chatModel.call(any(Prompt.class))).thenThrow(new IllegalStateException("rate limit"));

        assertThatThrownBy(() -> imageAnalysisService.analyseImages(List.of(image(400, 300)), owner))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("rate limit");
    }

    private void answerWith(String json) {
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(json)))));
    }

    private static ChatImageUiDTO image(int width, int height) {
        byte[] data = ImageProcessing.encodeJpeg(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB));
        ChatImageUiDTO image = new ChatImageUiDTO();
        image.setContentType("image/jpeg");
        image.setData(Base64.getEncoder().encodeToString(data));
        return image;
    }
}
