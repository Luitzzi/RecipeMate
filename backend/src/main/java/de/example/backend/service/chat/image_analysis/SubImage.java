package de.example.backend.service.chat.image_analysis;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Represents a sub-image inside a recipe image a user send to create a recipe.
 * For example the example images at the top of recipes in cook-books.
 */
@Getter
@AllArgsConstructor
public class SubImage {

    private String key;

    private String description;

}
