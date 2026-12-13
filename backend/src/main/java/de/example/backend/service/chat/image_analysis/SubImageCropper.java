package de.example.backend.service.chat.image_analysis;

import de.example.backend.boundary.dto.chat.ai.SubImageAiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.image_storage.ImageStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Crops the photos found by the image analysis and stores them as reserved images.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SubImageCropper {

    /**
     * Crops are recipe images, larger ones would only cost storage.
     */
    private static final int MAX_CROP_EDGE = 2048;
    private static final double CROP_PADDING_RATIO = 0.05;
    private static final int MAX_SUB_IMAGES_PER_IMAGE = 5;
    private static final String CROP_CONTENT_TYPE = "image/jpeg";

    private final ImageStorageService imageStorageService;

    /**
     * @param source         Image to crop from
     * @param boxes          Bounding boxes in pixels of the analysed image
     * @param analysedWidth  Width of the (downscaled) image the model saw
     * @param analysedHeight Height of the (downscaled) image the model saw
     * @return The stored sub-images, invalid or too small boxes are skipped
     */
    public List<SubImage> cropAndStore(
            BufferedImage source, List<SubImageAiDTO> boxes,
            int analysedWidth, int analysedHeight,
            UserEntity user) {
        List<SubImage> subImages = new ArrayList<>();
        for (SubImageAiDTO box : boxes) {
            if (subImages.size() >= MAX_SUB_IMAGES_PER_IMAGE)
                break;

            Optional<Rectangle> region = ImageProcessing.toSourceRegion(
                    box,
                    analysedWidth, analysedHeight,
                    source.getWidth(), source.getHeight(),
                    CROP_PADDING_RATIO);
            if (region.isEmpty()) {
                log.info("Skipping invalid or too small sub-image \"{}\"", box.getDescription());
                continue;
            }

            BufferedImage crop = ImageProcessing.downscale(ImageProcessing.crop(source, region.get()), MAX_CROP_EDGE);
            byte[] data = ImageProcessing.encodeJpeg(crop);
            String key = imageStorageService.storeImage(data, CROP_CONTENT_TYPE, user);
            subImages.add(new SubImage(key, box.getDescription()));
        }
        return subImages;
    }
}
