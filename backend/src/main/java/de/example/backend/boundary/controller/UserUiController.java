package de.example.backend.boundary.controller;

import de.example.backend.boundary.dto.user.UserAccountUiDTO;
import de.example.backend.boundary.dto.user.UserUiDTO;
import de.example.backend.entity.Language;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Read and update the profile of the current user")
public class UserUiController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Get the account (username, email) of the current user")
    public UserAccountUiDTO getAccount() {
        return userService.getCurrentAccount();
    }

    @GetMapping("/preferences")
    @Operation(summary = "Get the preferences of the current user")
    public UserUiDTO getPreferences(@RequestParam Language language) {
        UserEntity currentUser = userService.getCurrentUser();
        return userService.getPreferences(currentUser.getId(), language);
    }

    @PutMapping("/preferences")
    @Operation(summary = "Replace the preferences of the current user")
    public UserUiDTO updatePreferences(
            @RequestBody @Valid UserUiDTO userUiDTO,
            @RequestParam Language language) {
        UserEntity currentUser = userService.getCurrentUser();
        return userService.updatePreferences(currentUser.getId(), userUiDTO, language);
    }
}
