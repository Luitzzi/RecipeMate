package de.example.backend.service;

import de.example.backend.boundary.dto.chat.IncomingChatMessageUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.chat.ChatResponseUtils;
import de.example.backend.service.chat.advisor.CurrentViewAdvisor;
import de.example.backend.service.chat.advisor.ImageAnalysisAdvisor;
import de.example.backend.service.chat.image_analysis.ImageAnalysisResult;
import de.example.backend.service.chat.image_analysis.ImageAnalysisService;
import de.example.backend.service.exception.NoAccessException;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.exception.chat.ChatResponseFailedException;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;

import com.github.benmanes.caffeine.cache.*;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatClient mateChatClient;
    private final ChatMemory chatMemory;
    private final ImageAnalysisService imageAnalysisService;
    // Cache that maps the IDs of active chats to the ID of their owner and cleans
    // up the chat memory after chat expiration.
    private final Cache<UUID, UUID> activeChats = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(30))
            .removalListener((UUID id, UUID ownerId, RemovalCause cause) -> clearMemory(id))
            .build();

    private void clearMemory(UUID chatId) {
        chatMemory.clear(chatId.toString());
    }

    public UUID startChat(UserEntity subject) {
        UUID chatId = UUID.randomUUID();
        activeChats.put(chatId, subject.getId());
        return chatId;
    }

    public String getAnswer(IncomingChatMessageUiDTO request, UUID chatId, UserEntity subject) {
        assertHasAccess(chatId, subject);

        // Analyse the images first, only the result is passed on to the chat.
        List<ImageAnalysisResult> imageAnalyses = imageAnalysisService.analyseImages(request.getImages(), subject);
        String message = retrieveMessage(request);

        ChatResponse response = this.mateChatClient.prompt()
                // Advisor parameters (current view, image analyses & conversation ID)
                .advisors(advisor -> advisor
                        .param(CurrentViewAdvisor.CURRENT_VIEW, request.getCurrentView())
                        .param(ImageAnalysisAdvisor.IMAGE_ANALYSES, imageAnalyses)
                        .param(ChatMemory.CONVERSATION_ID, chatId.toString()))
                .user(message)
                .call()
                .chatResponse();

        boolean responseSuccess = isResponseSuccess(response);
        if (!responseSuccess)
            throw new ChatResponseFailedException();
        return extractAnswer(response);
    }

    private void assertHasAccess(UUID chatId, UserEntity subject) {
        UUID ownerId = this.activeChats.getIfPresent(chatId);
        if (ownerId == null)
            throw new NotFoundException("Chat " + chatId);
        if (!ownerId.equals(subject.getId()))
            throw new NoAccessException("Chat " + chatId, subject.getId().toString());
    }

    private String retrieveMessage(IncomingChatMessageUiDTO request) {
        boolean isMessagePresent = request.getMessage() != null &&
                !request.getMessage().isBlank();

        if (!isMessagePresent) {
            return "(The user sent images without a message.)";
        }
        return request.getMessage();
    }

    private static String extractAnswer(ChatResponse response) {
        return ChatResponseUtils.texts(response)
                .collect(Collectors.joining("\n\n"));
    }

    private static boolean isResponseSuccess(ChatResponse response) {
        String reason = response.getResult().getMetadata().getFinishReason();
        return switch (reason.toLowerCase()) {
            case "stop_sequence", "end_turn" -> true;
            default -> false;
        };
    }
}
