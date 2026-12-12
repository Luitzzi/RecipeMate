package de.example.backend.boundary.controller;

import java.time.Duration;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.RequestMapping;

import de.example.backend.boundary.dto.chat.IncomingChatMessageUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.ChatService;
import de.example.backend.service.UserService;
import de.example.backend.service.exception.RateLimitExceededException;
import de.example.backend.service.util.KeyedRateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Chats", description = "Create and interact with chats")
public class ChatUiController {

    private final KeyedRateLimiter<UUID> chatRateLimiter = new KeyedRateLimiter<>(40, Duration.ofMinutes(5));

    private final ChatService chatBA;
    private final UserService userService;

    @PostMapping("/")
    @Operation(summary = "Create a new chat")
    UUID createChat() {
        UserEntity owner = userService.getCurrentUser();
        assertWithinRateLimit(owner);
        return this.chatBA.startChat(owner);
    }

    @PostMapping("/{chatId}")
    @Operation(summary = "Send a message to an existing chat")
    @ApiResponse(responseCode = "404", description = "Chat not found")
    @ApiResponse(responseCode = "502", description = "AI service unavailable or returned an error")
    @ApiResponse(responseCode = "503", description = "AI service overloaded, try again later")
    ResponseEntity<String> answerMessage(
            @PathVariable UUID chatId,
            @Valid @RequestBody IncomingChatMessageUiDTO request) {
        UserEntity owner = userService.getCurrentUser();
        assertWithinRateLimit(owner);
        String message = chatBA.getAnswer(request, chatId, owner);
        return ResponseEntity.ok(message);
    }

    private void assertWithinRateLimit(UserEntity subject) {
        if (!chatRateLimiter.tryConsume(subject.getId()))
            throw new RateLimitExceededException();
    }
}
