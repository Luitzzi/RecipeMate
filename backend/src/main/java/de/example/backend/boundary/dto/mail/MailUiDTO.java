package de.example.backend.boundary.dto.mail;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MailUiDTO {

    @NotNull
    @Email
    private String recipient;

    @NotNull
    @Size(max = 255)
    private String subject;

    @Nullable
    @Size(max = 10000)
    private String body;
}
