package de.example.backend.boundary.dto.chat;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class IncomingChatMessageUiDTO {

    public static final int MAX_IMAGES = 5;

    @Nullable
    private String message;

    @NotNull
    @Size(max = MAX_IMAGES)
    private List<@Valid @NotNull ChatImageUiDTO> images = new ArrayList<>();

    @NotNull
    @Valid
    private CurrentViewUiDTO currentView;

    @JsonIgnore
    @AssertTrue(message = "A message or at least one image is required")
    public boolean isMessageOrImagePresent() {
        boolean hasMessage = message != null && !message.isBlank();
        boolean hasImages = images != null && !images.isEmpty();
        return hasMessage || hasImages;
    }
}
