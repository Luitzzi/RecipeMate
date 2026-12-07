package de.example.backend.service.chat.image_analysis;

import de.example.backend.boundary.dto.chat.ChatImageUiDTO;
import de.example.backend.boundary.dto.chat.ai.ImageAnalysisAiDTO;
import de.example.backend.boundary.dto.chat.ai.SubImageAiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.chat.ChatResponseUtils;
import de.example.backend.service.exception.chat.ChatResponseFailedException;
import de.example.backend.service.exception.image.InvalidImageException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
@RequiredArgsConstructor
public class ImageAnalysisService {

    /**
     * Claude scales larger images down itself, so the bounding boxes would not
     * match the image we know the size of.
     */
    private static final int ANALYSIS_MAX_EDGE = 1568;

    private static final BeanOutputConverter<ImageAnalysisAiDTO> ANALYSIS_CONVERTER = new BeanOutputConverter<>(
            ImageAnalysisAiDTO.class);

    private final ChatClient imageAnalysisChatClient;
    private final ChatImageDecoder chatImageDecoder;
    private final SubImageCropper subImageCropper;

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
                .map(chatImageDecoder::decode)
                .toList();

        List<Analysis> analyses = analyseInParallel(sources);

        List<ImageAnalysisResult> results = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            Analysis analysis = analyses.get(i);
            List<SubImageAiDTO> boxes = Optional.ofNullable(analysis.output().getSubImages()).orElse(List.of());
            List<SubImage> subImages = subImageCropper.cropAndStore(
                    sources.get(i), boxes, analysis.width(), analysis.height(), user);
            results.add(new ImageAnalysisResult(
                    analysis.output().isContainsRecipe(),
                    analysis.output().getAnalysis(),
                    subImages));
        }
        return results;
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
        return new Analysis(analysed.getWidth(), analysed.getHeight(), output);
    }

    /**
     * Output of the model and the size of the image it saw.
     */
    private record Analysis(int width, int height, ImageAnalysisAiDTO output) {
    }
}
