package de.example.backend.service.chat.image_analysis;

import de.example.backend.boundary.dto.chat.ai.SubImageAiDTO;
import de.example.backend.service.exception.image.InvalidImageException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.Optional;

/**
 * Decoding, scaling and cropping of images with plain {@link ImageIO}.
 * Supports JPEG and PNG, the formats ImageIO reads without extra plugins.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ImageProcessing {

    /**
     * Crops smaller than this (in source pixels) are too small to be useful as recipe images.
     */
    public static final int MIN_CROP_EDGE = 64;

    /**
     * Decodes the image. The dimensions are checked before the pixels are read,
     * so a small file declaring huge dimensions can not exhaust the memory.
     *
     * @throws InvalidImageException If the data is no readable image or an edge exceeds {@code maxEdge}
     */
    public static BufferedImage decode(byte[] data, int maxEdge) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext())
                throw new InvalidImageException("Image could not be decoded");

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (reader.getWidth(0) > maxEdge || reader.getHeight(0) > maxEdge)
                    throw new InvalidImageException("Image exceeds %d pixels per edge".formatted(maxEdge));
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new InvalidImageException("Image could not be decoded");
        }
    }

    /**
     * Scales the image down so that its longer edge is at most {@code maxEdge}.
     * The result is always an opaque RGB image, so it can be encoded as JPEG.
     */
    public static BufferedImage downscale(BufferedImage image, int maxEdge) {
        double scale = Math.min(1.0, (double) maxEdge / Math.max(image.getWidth(), image.getHeight()));
        int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
        return draw(image, new Rectangle(0, 0, image.getWidth(), image.getHeight()), width, height);
    }

    /**
     * Maps a bounding box from the analysed (downscaled) image to the source image
     * and adds padding, because the model's coordinates are only approximate.
     *
     * @return The region in the source image, empty if the box is invalid or too small
     */
    public static Optional<Rectangle> toSourceRegion(
            SubImageAiDTO box,
            int analysedWidth, int analysedHeight,
            int sourceWidth, int sourceHeight,
            double paddingRatio) {
        int left = clamp(box.getLeft(), analysedWidth);
        int top = clamp(box.getTop(), analysedHeight);
        int right = clamp(box.getRight(), analysedWidth);
        int bottom = clamp(box.getBottom(), analysedHeight);
        if (right <= left || bottom <= top)
            return Optional.empty();

        double scaleX = (double) sourceWidth / analysedWidth;
        double scaleY = (double) sourceHeight / analysedHeight;
        double padX = (right - left) * paddingRatio;
        double padY = (bottom - top) * paddingRatio;

        int sourceLeft = clamp((int) Math.floor((left - padX) * scaleX), sourceWidth);
        int sourceTop = clamp((int) Math.floor((top - padY) * scaleY), sourceHeight);
        int sourceRight = clamp((int) Math.ceil((right + padX) * scaleX), sourceWidth);
        int sourceBottom = clamp((int) Math.ceil((bottom + padY) * scaleY), sourceHeight);

        Rectangle region = new Rectangle(
                sourceLeft, sourceTop,
                sourceRight - sourceLeft, sourceBottom - sourceTop);
        if (region.width < MIN_CROP_EDGE || region.height < MIN_CROP_EDGE)
            return Optional.empty();
        return Optional.of(region);
    }

    public static BufferedImage crop(BufferedImage image, Rectangle region) {
        return draw(image, region, region.width, region.height);
    }

    public static byte[] encodeJpeg(BufferedImage image) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "jpg", output))
                throw new IllegalStateException("No JPEG writer available");
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Draws the region of the image onto a new opaque RGB image of the given size.
     * Transparent areas become white.
     */
    private static BufferedImage draw(BufferedImage image, Rectangle region, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.drawImage(image,
                    0, 0, width, height,
                    region.x, region.y, region.x + region.width, region.y + region.height,
                    null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    private static int clamp(int value, int max) {
        return Math.clamp(value, 0, max);
    }
}
