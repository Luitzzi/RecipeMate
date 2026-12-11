package de.example.backend.boundary.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * An image sent with a chat message. It is only analysed and never stored.
 */
@Getter
@Setter
@NoArgsConstructor
public class ChatImageUiDTO {

    public static final int MAX_SIZE_BYTES = 5 * 1024 * 1024;
    /**
     * Base64 length of an image with {@link #MAX_SIZE_BYTES}.
     */
    public static final int MAX_DATA_LENGTH = 4 * ((MAX_SIZE_BYTES + 2) / 3);

    @NotBlank
    private String contentType;

    /**
     * Base64 encoded image data, without a "data:" prefix.
     */
    @NotBlank
    @Size(max = MAX_DATA_LENGTH)
    private String data;
}
