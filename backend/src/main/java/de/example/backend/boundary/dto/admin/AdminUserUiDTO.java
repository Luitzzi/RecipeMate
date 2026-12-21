package de.example.backend.boundary.dto.admin;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * A user as listed in the admin user overview.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserUiDTO {

    @NotNull
    private UUID id;

    @Nullable
    private String username;

    @Nullable
    private String email;

    /**
     * Number of recipes the user owns.
     */
    private long recipeCount;

    /**
     * false: the user has not finished the preferences wizard yet.
     */
    private boolean onboardingCompleted;
}
