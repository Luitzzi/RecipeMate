package de.example.backend.service;

import de.example.backend.boundary.dto.chat.ChatRequestUiDTO;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.service.chat.ChatResponseUtils;
import de.example.backend.service.chat.advisor.CurrentViewAdvisor;
import de.example.backend.service.chat.advisor.ImageAnalysisAdvisor;
import de.example.backend.service.chat.image_analysis.ImageAnalysisResult;
import de.example.backend.service.chat.image_analysis.ImageAnalysisService;
import de.example.backend.service.chat.tool.FolderTools;
import de.example.backend.service.chat.tool.RecipeTools;
import de.example.backend.service.chat.tool.SearchTools;
import de.example.backend.service.chat.tool.UnitTools;
import de.example.backend.service.exception.NoAccessException;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.exception.chat.ChatResponseFailedException;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import com.github.benmanes.caffeine.cache.*;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ChatService {

    // Used as user text when the user only sends images
    static final String IMAGES_ONLY_MESSAGE = "(The user sent images without a message.)";

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final ImageAnalysisService imageAnalysisService;

    // Cache that maps the IDs of active chats to the ID of their owner and cleans
    // up the chat memory after chat expiration.
    private final Cache<UUID, UUID> activeChats;

    public ChatService(ChatClient.Builder builder,
                       @Value("classpath:prompts/mate.md") Resource systemPrompt,
                       UnitTools unitTools,
                       RecipeTools recipeTools,
                       SearchTools searchTools,
                       FolderTools folderTools,
                       ImageAnalysisService imageAnalysisService) {

        this.imageAnalysisService = imageAnalysisService;

        this.chatMemory = MessageWindowChatMemory.builder()
                .maxMessages(200)
                .build();

        this.activeChats = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(30))
                .removalListener((UUID id, UUID ownerId, RemovalCause cause) -> this.chatMemory
                        .clear(id.toString()))
                .build();

        this.chatClient = builder
                // Set the system prompt for the chat client.
                .defaultSystem(systemPrompt)
                // Advisors ("middlewares")
                .defaultAdvisors(
                        // Injects the current view of the UI into the chat context.
                        new CurrentViewAdvisor()
                                .setOrder(ToolCallingAdvisor.DEFAULT_ORDER - 100), // low order => runs early
                        // Appends the analysis of the images sent with the message.
                        new ImageAnalysisAdvisor()
                                .setOrder(ToolCallingAdvisor.DEFAULT_ORDER - 90),
                        // Stores and injects the conversation history.
                        MessageChatMemoryAdvisor.builder(this.chatMemory)
                                .order(ToolCallingAdvisor.DEFAULT_ORDER + 100) // high order => runs late
                                .build())
                // Tools (can be called by the LLM)
                .defaultTools(
                        unitTools,
                        recipeTools,
                        searchTools,
                        folderTools)
                .build();
    }

    public UUID startChat(UserEntity subject) {
        UUID chatId = UUID.randomUUID();
        activeChats.put(chatId, subject.getId());
        return chatId;
    }

    public String sendMessage(ChatRequestUiDTO request, UUID chatId, UserEntity subject) {
        assertHasAccess(chatId, subject);

        // Analyse the images first, only the result is passed on to the chat
        // Empty messages are only possible when images are added
        List<ImageAnalysisResult> imageAnalyses = imageAnalysisService.analyse(request.getImages(), subject);
        String message = request.getMessage() == null || request.getMessage().isBlank()
                ? IMAGES_ONLY_MESSAGE
                : request.getMessage();

        ChatResponse response = this.chatClient.prompt()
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
