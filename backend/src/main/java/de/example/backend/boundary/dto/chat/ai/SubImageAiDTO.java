package de.example.backend.boundary.dto.chat.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A photo inside an analysed image, located by its bounding box in pixels.
 */
@Getter
@Setter
@NoArgsConstructor
public class SubImageAiDTO {

    @JsonPropertyDescription("What the photo shows, e.g. \"finished dish\" or \"dough after kneading\"")
    private String description;

    @JsonPropertyDescription("Left edge of the photo in pixels")
    private int left;

    @JsonPropertyDescription("Top edge of the photo in pixels")
    private int top;

    @JsonPropertyDescription("Right edge of the photo in pixels")
    private int right;

    @JsonPropertyDescription("Bottom edge of the photo in pixels")
    private int bottom;
}
