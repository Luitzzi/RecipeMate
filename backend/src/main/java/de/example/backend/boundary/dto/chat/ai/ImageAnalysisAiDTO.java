package de.example.backend.boundary.dto.chat.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Structured output of the image analysis model.
 */
@Getter
@Setter
@NoArgsConstructor
public class ImageAnalysisAiDTO {

    @JsonPropertyDescription("True if the image contains a recipe (ingredients or preparation steps), false otherwise")
    private boolean containsRecipe;

    @JsonPropertyDescription("Analysis of the image: its full content as Markdown, see the instructions")
    private String analysis;

    @JsonPropertyDescription("Photos inside the image that are worth keeping as recipe images. Empty if there are none")
    private List<SubImageAiDTO> subImages = new ArrayList<>();
}
