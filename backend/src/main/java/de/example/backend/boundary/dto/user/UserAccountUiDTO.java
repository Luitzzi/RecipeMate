package de.example.backend.boundary.dto.user;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Account data of a user. Managed in Keycloak, read-only here.
 */
@Getter
@Setter
@NoArgsConstructor
public class UserAccountUiDTO {

    @NotNull
    private UUID id;

    @Nullable
    private String username;

    @Nullable
    private String email;
}
