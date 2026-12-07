package de.example.backend.service.chat.image_analysis;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ImageAnalysisResult {

    // Handles edge-case that user send an image
    // that the model does not recognize as a recipe
    private boolean containsRecipe;

    private String description;

    private List<SubImage> subImages;

}