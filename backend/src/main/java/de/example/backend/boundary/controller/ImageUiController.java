package de.example.backend.boundary.controller;

import de.example.backend.boundary.dto.image_storage.ImageUrlUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.UserService;
import de.example.backend.service.image_storage.ImageStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;

@RestController
@RequestMapping("/api/images")
@Tag(name = "Image storage", description = "Request upload and download urls")
@RequiredArgsConstructor
public class ImageUiController {

    private final ImageStorageService imageStorageService;

    private final UserService userService;

    @GetMapping("/uploadUrl")
    @Operation(summary = "Get an upload url.")
    public ImageUrlUiDTO getUploadUrl(
            @RequestParam String contentType) {
        return imageStorageService.createUploadUrl(contentType, userService.getCurrentUser());
    }

    @GetMapping("/downloadUrl")
    @Operation(summary = "Get a download url.")
    public ImageUrlUiDTO getDownloadUrl(
            @RequestParam String key) {
        UserEntity user = userService.getCurrentUser();
        return imageStorageService.getDownloadUrl(key, user);
    }

    @PostMapping("/downloadUrls")
    @Operation(summary = "Get multiple download urls sorted by imageKeys.")
    public List<ImageUrlUiDTO> getSortedDownloadUrls(
            @RequestBody List<String> imageKeys) {
        UserEntity user = userService.getCurrentUser();
        return imageStorageService.getSortedDownloadUrls(imageKeys, user);
    }
}
