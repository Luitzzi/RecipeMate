package de.example.backend.chat;

import de.example.backend.boundary.dto.chat.ai.SubImageAiDTO;
import de.example.backend.service.chat.image_analysis.ImageProcessing;
import de.example.backend.service.exception.image.InvalidImageException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageProcessingTest {

    @Test
    void decode_rejectsNonImageData() {
        byte[] data = "no image".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> ImageProcessing.decode(data, 4096))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void decode_readsEncodedImage() {
        byte[] data = ImageProcessing.encodeJpeg(new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB));

        BufferedImage decoded = ImageProcessing.decode(data, 4096);

        assertThat(decoded.getWidth()).isEqualTo(200);
        assertThat(decoded.getHeight()).isEqualTo(100);
    }

    @Test
    void decode_rejectsImageExceedingMaxEdge() {
        // Small file, large dimensions: rejected before the pixels are read
        byte[] data = encodePng(new BufferedImage(5000, 1, BufferedImage.TYPE_BYTE_BINARY));

        assertThatThrownBy(() -> ImageProcessing.decode(data, 4096))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("4096");
    }

    @Test
    void downscale_keepsAspectRatio() {
        BufferedImage image = new BufferedImage(3000, 1500, BufferedImage.TYPE_INT_RGB);

        BufferedImage scaled = ImageProcessing.downscale(image, 1500);

        assertThat(scaled.getWidth()).isEqualTo(1500);
        assertThat(scaled.getHeight()).isEqualTo(750);
    }

    @Test
    void downscale_doesNotUpscaleSmallImages() {
        BufferedImage image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);

        BufferedImage scaled = ImageProcessing.downscale(image, 1500);

        assertThat(scaled.getWidth()).isEqualTo(800);
        assertThat(scaled.getHeight()).isEqualTo(600);
        // Converted to RGB so it can be encoded as JPEG
        assertThat(scaled.getType()).isEqualTo(BufferedImage.TYPE_INT_RGB);
    }

    @Test
    void toSourceRegion_scalesBoxToSourceImage() {
        SubImageAiDTO box = box(100, 50, 300, 250);

        Optional<Rectangle> region = ImageProcessing.toSourceRegion(box, 1000, 500, 2000, 1000, 0);

        assertThat(region).contains(new Rectangle(200, 100, 400, 400));
    }

    @Test
    void toSourceRegion_addsPadding() {
        SubImageAiDTO box = box(100, 100, 200, 200);

        Optional<Rectangle> region = ImageProcessing.toSourceRegion(box, 1000, 1000, 1000, 1000, 0.1);

        assertThat(region).contains(new Rectangle(90, 90, 120, 120));
    }

    @Test
    void toSourceRegion_clampsToImageBounds() {
        SubImageAiDTO box = box(-50, -50, 1200, 600);

        Optional<Rectangle> region = ImageProcessing.toSourceRegion(box, 1000, 500, 1000, 500, 0.05);

        assertThat(region).contains(new Rectangle(0, 0, 1000, 500));
    }

    @Test
    void toSourceRegion_rejectsInvertedBox() {
        SubImageAiDTO box = box(300, 50, 100, 250);

        assertThat(ImageProcessing.toSourceRegion(box, 1000, 500, 1000, 500, 0)).isEmpty();
    }

    @Test
    void toSourceRegion_rejectsTooSmallBox() {
        SubImageAiDTO box = box(0, 0, ImageProcessing.MIN_CROP_EDGE - 1, 200);

        assertThat(ImageProcessing.toSourceRegion(box, 1000, 500, 1000, 500, 0)).isEmpty();
    }

    @Test
    void crop_returnsRegionOfImage() {
        BufferedImage image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
        image.setRGB(150, 120, 0xFF0000);

        BufferedImage cropped = ImageProcessing.crop(image, new Rectangle(100, 100, 100, 50));

        assertThat(cropped.getWidth()).isEqualTo(100);
        assertThat(cropped.getHeight()).isEqualTo(50);
        assertThat(cropped.getRGB(50, 20) & 0xFFFFFF).isEqualTo(0xFF0000);
    }

    private static byte[] encodePng(BufferedImage image) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static SubImageAiDTO box(int left, int top, int right, int bottom) {
        SubImageAiDTO box = new SubImageAiDTO();
        box.setDescription("finished dish");
        box.setLeft(left);
        box.setTop(top);
        box.setRight(right);
        box.setBottom(bottom);
        return box;
    }
}
