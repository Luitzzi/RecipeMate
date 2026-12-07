package de.example.backend.service.chat.image_analysis;

import de.example.backend.boundary.dto.chat.ChatImageUiDTO;
import de.example.backend.boundary.dto.chat.ai.ImageAnalysisAiDTO;
import de.example.backend.boundary.dto.chat.ai.SubImageAiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.chat.ChatResponseUtils;
import de.example.backend.service.exception.chat.ChatResponseFailedException;
import de.example.backend.service.exception.image.InvalidImageException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Analyses images sent in the chat: extracts their content as Markdown and
 * crops photos (e.g. of the finished dish) as reserved images.
 * The images themselves are never stored.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageAnalysisService {

    /**
     * Claude scales larger images down itself, so the bounding boxes would not
     * match the image we know the size of.
     */
    private static final int ANALYSIS_MAX_EDGE = 1568;

    private final ChatClient imageAnalysisChatClient;

    private final ChatImageDecoder chatImageDecoder;

    private final SubImageCropper subImageCropper;

    private static final BeanOutputConverter<ImageAnalysisAiDTO> ANALYSIS_CONVERTER = new BeanOutputConverter<>(
            ImageAnalysisAiDTO.class);

    @Value("${recipemate.ai.image-analysis.max-parallel-calls}")
    private int imageAnalysisMaxParallelCalls;

    /**
     * Shared by all requests: limits the parallel analyses because of the rate limits of the API.
     */
    private ExecutorService imageAnalysisExecutor;

    // The value of imageAnalysisMaxParallelCalls is only set after the construction
    @PostConstruct
    private void createExecutor() {
        imageAnalysisExecutor = Executors.newFixedThreadPool(imageAnalysisMaxParallelCalls);
    }

    @PreDestroy
    private void shutdownExecutor() {
        imageAnalysisExecutor.shutdown();
    }

    /**
     * Analyses the images in parallel and stores the cropped sub-images for the user.
     *
     * @return One result per image, in the order of the given images
     * @throws InvalidImageException If an image is invalid. No image is analysed then.
     */
    public List<ImageAnalysisResult> analyseImages(List<ChatImageUiDTO> images, UserEntity user) {
        if (images.isEmpty())
            return List.of();

        // Validate all images before the first (expensive) model call
        List<BufferedImage> decodedImages = images.stream()
                .map(chatImageDecoder::decode)
                .toList();

        List<ImageAnalysis> imageAnalyses = analyseInParallel(decodedImages);

        List<ImageAnalysisResult> results = new ArrayList<>();
        for (int i = 0; i < decodedImages.size(); i++) {
            ImageAnalysis imageAnalysis = imageAnalyses.get(i);
            ImageAnalysisAiDTO output = imageAnalysis.getAnalysis();
            List<SubImageAiDTO> boxes = Optional.ofNullable(output.getSubImages()).orElse(List.of());
            List<SubImage> subImages = subImageCropper.cropAndStore(
                    decodedImages.get(i), boxes, imageAnalysis.getWidth(), imageAnalysis.getHeight(), user);
            results.add(new ImageAnalysisResult(
                    output.isContainsRecipe(),
                    output.getAnalysis(),
                    subImages));
        }
        return results;
    }

    private List<ImageAnalysis> analyseInParallel(List<BufferedImage> sources) {
        List<Future<ImageAnalysis>> futures = sources.stream()
                .map(source -> imageAnalysisExecutor.submit(() -> analyse(source)))
                .toList();
        return futures.stream()
                .map(this::waitForResult)
                .toList();
    }

    private ImageAnalysis analyse(BufferedImage source) {
        BufferedImage analysed = ImageProcessing.downscale(source, ANALYSIS_MAX_EDGE);
        byte[] data = ImageProcessing.encodeJpeg(analysed);

        ChatResponse response = imageAnalysisChatClient.prompt()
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
        if (output == null || output.getAnalysis() == null)
            throw new ChatResponseFailedException();
        return new ImageAnalysis(analysed.getWidth(), analysed.getHeight(), output);
    }

    private ImageAnalysis waitForResult(Future<ImageAnalysis> future) {
        try {
            return future.get();
        } catch (ExecutionException e) {
            // Keep the cause, the exception handler maps errors of the AI service
            if (e.getCause() instanceof RuntimeException cause)
                throw cause;
            log.error("Image analysis failed", e);
            throw new ChatResponseFailedException();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ChatResponseFailedException();
        }
    }
}
