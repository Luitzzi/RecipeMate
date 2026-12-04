package de.example.backend.service.chat.image_analysis;

import de.example.backend.boundary.dto.chat.ChatImageUiDTO;
import de.example.backend.boundary.dto.chat.ai.ImageAnalysisAiDTO;
import de.example.backend.boundary.dto.chat.ai.SubImageAiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.chat.ChatResponseUtils;
import de.example.backend.service.exception.chat.ChatResponseFailedException;
import de.example.backend.service.exception.image.InvalidImageException;
import de.example.backend.service.image_storage.ImageStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Analyses images sent in the chat: extracts their content as Markdown and
 * crops photos (e.g. of the finished dish) as reserved images.
 * The images themselves are never stored.
 */
@Slf4j
@Service
public class ImageAnalysisService {

    static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");
    static final int MAX_IMAGE_SIZE_BYTES = ChatImageUiDTO.MAX_SIZE_BYTES;
    /**
     * The frontend sends at most 2048 px, larger images are rejected before decoding.
     */
    static final int MAX_SOURCE_EDGE = 4096;
    /**
     * Crops are recipe images, larger ones would only cost storage.
     */
    static final int MAX_CROP_EDGE = 2048;
    /**
     * Claude scales larger images down itself, so the bounding boxes would not
     * match the image we know the size of.
     */
    static final int ANALYSIS_MAX_EDGE = 1568;
    static final double CROP_PADDING_RATIO = 0.05;
    static final int MAX_SUB_IMAGES_PER_IMAGE = 5;
    private static final String CROP_CONTENT_TYPE = "image/jpeg";
    private static final int MAX_OUTPUT_TOKENS = 8192;

    static final BeanOutputConverter<ImageAnalysisAiDTO> ANALYSIS_CONVERTER = new BeanOutputConverter<>(
            ImageAnalysisAiDTO.class);

    private final ChatClient analysisChatClient;
    private final ImageStorageService imageStorageService;

    public ImageAnalysisService(
            ChatClient.Builder builder,
            @Value("classpath:prompts/image-analysis.md") Resource systemPrompt,
            @Value("${recipemate.ai.image-analysis.model}") String model,
            ImageStorageService imageStorageService) {
        this.analysisChatClient = builder
                .defaultSystem(systemPrompt)
                // Native structured output, the response text is guaranteed to match the schema
                .defaultOptions(AnthropicChatOptions.builder()
                        .model(model)
                        .maxTokens(MAX_OUTPUT_TOKENS)
                        .outputSchema(ANALYSIS_CONVERTER.getJsonSchema()))
                .build();
        this.imageStorageService = imageStorageService;
    }

    /**
     * Analyses the images in parallel and stores the cropped sub-images for the user.
     *
     * @return One result per image, in the order of the given images
     * @throws InvalidImageException If an image is invalid. No image is analysed then.
     */
    public List<ImageAnalysisResult> analyse(List<ChatImageUiDTO> images, UserEntity user) {
        if (images.isEmpty())
            return List.of();

        // Validate all images before the first (expensive) model call
        List<BufferedImage> sources = images.stream()
                .map(ImageAnalysisService::decode)
                .toList();

        List<Analysis> analyses = analyseInParallel(sources);

        List<ImageAnalysisResult> results = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            Analysis analysis = analyses.get(i);
            List<ImageAnalysisResult.SubImage> subImages = storeSubImages(sources.get(i), analysis, user);
            results.add(new ImageAnalysisResult(
                    analysis.output().isContainsRecipe(),
                    analysis.output().getMarkdown(),
                    subImages));
        }
        return results;
    }

    private static BufferedImage decode(ChatImageUiDTO image) {
        if (!ALLOWED_TYPES.contains(image.getContentType()))
            throw new InvalidImageException("Content type %s is not allowed".formatted(image.getContentType()));

        // Check the encoded length first, decoding needs memory
        if (image.getData().length() > ChatImageUiDTO.MAX_DATA_LENGTH)
            throw new InvalidImageException("Image exceeds the maximum size");

        byte[] data;
        try {
            data = Base64.getDecoder().decode(image.getData());
        } catch (IllegalArgumentException e) {
            throw new InvalidImageException("Image data is not valid base64");
        }
        if (data.length > MAX_IMAGE_SIZE_BYTES)
            throw new InvalidImageException("Image exceeds the maximum size");
        return ImageProcessing.decode(data, MAX_SOURCE_EDGE);
    }

    private List<Analysis> analyseInParallel(List<BufferedImage> sources) {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            List<CompletableFuture<Analysis>> futures = sources.stream()
                    .map(source -> CompletableFuture.supplyAsync(() -> analyse(source), executor))
                    .toList();
            return futures.stream()
                    .map(CompletableFuture::join)
                    .toList();
        } catch (CompletionException e) {
            // One analysis failed, the results of the others are useless
            executor.shutdownNow();
            if (e.getCause() instanceof RuntimeException cause)
                throw cause;
            throw e;
        } finally {
            executor.close();
        }
    }

    private Analysis analyse(BufferedImage source) {
        BufferedImage analysed = ImageProcessing.downscale(source, ANALYSIS_MAX_EDGE);
        byte[] data = ImageProcessing.encodeJpeg(analysed);

        ChatResponse response = analysisChatClient.prompt()
                .user(user -> user
                        .text("The image is %d x %d pixels.".formatted(analysed.getWidth(), analysed.getHeight()))
                        .media(MimeTypeUtils.IMAGE_JPEG, new ByteArrayResource(data)))
                .call()
                .chatResponse();

        ImageAnalysisAiDTO output;
        try {
            output = ANALYSIS_CONVERTER.convert(ChatResponseUtils.firstText(response));
        } catch (RuntimeException e) {
            log.error("Image analysis returned an invalid response", e);
            throw new ChatResponseFailedException();
        }
        if (output == null || output.getMarkdown() == null)
            throw new ChatResponseFailedException();
        return new Analysis(analysed.getWidth(), analysed.getHeight(), output);
    }

    private List<ImageAnalysisResult.SubImage> storeSubImages(
            BufferedImage source, Analysis analysis, UserEntity user) {
        List<SubImageAiDTO> boxes = Optional.ofNullable(analysis.output().getSubImages()).orElse(List.of());

        List<ImageAnalysisResult.SubImage> subImages = new ArrayList<>();
        for (SubImageAiDTO box : boxes) {
            if (subImages.size() >= MAX_SUB_IMAGES_PER_IMAGE)
                break;

            Optional<Rectangle> region = ImageProcessing.toSourceRegion(
                    box,
                    analysis.width(), analysis.height(),
                    source.getWidth(), source.getHeight(),
                    CROP_PADDING_RATIO);
            if (region.isEmpty()) {
                log.info("Skipping invalid or too small sub-image \"{}\"", box.getDescription());
                continue;
            }

            BufferedImage crop = ImageProcessing.downscale(ImageProcessing.crop(source, region.get()), MAX_CROP_EDGE);
            byte[] data = ImageProcessing.encodeJpeg(crop);
            String key = imageStorageService.storeImage(data, CROP_CONTENT_TYPE, user);
            subImages.add(new ImageAnalysisResult.SubImage(key, box.getDescription()));
        }
        return subImages;
    }

    /**
     * Output of the model and the size of the image it saw.
     */
    private record Analysis(int width, int height, ImageAnalysisAiDTO output) {
    }
}
