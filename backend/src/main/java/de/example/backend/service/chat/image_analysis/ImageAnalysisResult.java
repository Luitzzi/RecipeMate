package de.example.backend.service.chat.image_analysis;

import java.util.List;

/**
 * Result of the analysis of one chat image.
 *
 * @param containsRecipe Whether the image contains a recipe
 * @param description    Content of the image as Markdown
 * @param subImages      Photos cropped from the image and stored as reserved images
 */
public record ImageAnalysisResult(
        boolean containsRecipe,
        String description,
        List<SubImage> subImages) {

    public record SubImage(String key, String description) {
    }
}
