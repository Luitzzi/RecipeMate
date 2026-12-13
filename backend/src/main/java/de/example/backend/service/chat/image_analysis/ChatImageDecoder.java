package de.example.backend.service.chat.image_analysis;

import de.example.backend.boundary.dto.chat.ChatImageUiDTO;
import de.example.backend.service.exception.image.InvalidImageException;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.util.Base64;
import java.util.Set;

/**
 * Validates and decodes an image sent in the chat.
 * The length of the encoded data is already limited by {@link ChatImageUiDTO}.
 */
@Component
public class ChatImageDecoder {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");
    /**
     * The frontend sends at most 2048 px, larger images are rejected before decoding.
     * Avoids decompression bombs.
     */
    private static final int MAX_SOURCE_EDGE = 4096;

    /**
     * @throws InvalidImageException If the type, size or content of the image is invalid
     */
    public BufferedImage decode(ChatImageUiDTO image) {
        if (!ALLOWED_TYPES.contains(image.getContentType()))
            throw new InvalidImageException("Content type %s is not allowed".formatted(image.getContentType()));

        byte[] data;
        try {
            data = Base64.getDecoder().decode(image.getData());
        } catch (IllegalArgumentException e) {
            throw new InvalidImageException("Image data is not valid base64");
        }
        // The length limit of the DTO allows up to two bytes more than the maximum size
        if (data.length > ChatImageUiDTO.MAX_SIZE_BYTES)
            throw new InvalidImageException("Image exceeds the maximum size");
        return ImageProcessing.decode(data, MAX_SOURCE_EDGE);
    }
}
