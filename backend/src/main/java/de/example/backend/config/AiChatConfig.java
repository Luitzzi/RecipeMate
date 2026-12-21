package de.example.backend.config;

import de.example.backend.boundary.dto.chat.ai.ImageAnalysisAiDTO;
import de.example.backend.boundary.dto.recipe.ai.RecipeValidationAiDTO;
import de.example.backend.service.chat.advisor.CurrentViewAdvisor;
import de.example.backend.service.chat.advisor.ImageAnalysisAdvisor;
import de.example.backend.service.chat.tool.FolderTools;
import de.example.backend.service.chat.tool.RecipeTools;
import de.example.backend.service.chat.tool.SearchTools;
import de.example.backend.service.chat.tool.UnitTools;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
public class AiChatConfig {

    private final int MAX_MESSAGES_IN_MEMORY = 200;
    private static final int IMAGE_ANALYSIS_MAX_OUTPUT_TOKENS = 8192;

    @Value("classpath:prompts/mate.md")
    private Resource mateSystemPrompt;

    @Value("classpath:prompts/recipe-validator.md")
    private Resource validatorSystemPrompt;

    @Value("classpath:prompts/image-analysis.md")
    private Resource imageAnalysisSystemPrompt;

    @Value("${recipemate.ai.image-analysis.model}")
    private String imageAnalysisModel;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(MAX_MESSAGES_IN_MEMORY)
                .build();
    }

    @Bean
    public ChatClient mateChatClient(
            ChatClient.Builder builder, ChatMemory chatMemory,
            UnitTools unitTools, RecipeTools recipeTools,
            SearchTools searchTools, FolderTools folderTools
    ) {
        return builder
                // Set the system prompt for the chat client.
                .defaultSystem(mateSystemPrompt)
                // Advisors ("middlewares")
                .defaultAdvisors(
                        // Injects the current view of the UI into the chat context.
                        new CurrentViewAdvisor()
                                .setOrder(ToolCallingAdvisor.DEFAULT_ORDER - 100), // low order => runs early
                        // Appends the analysis of the images sent with the message.
                        new ImageAnalysisAdvisor()
                                .setOrder(ToolCallingAdvisor.DEFAULT_ORDER - 90),
                        // Stores and injects the conversation history.
                        MessageChatMemoryAdvisor.builder(chatMemory)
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

    @Bean
    public ChatClient validatorChatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem(validatorSystemPrompt)
                // Native structured output, the response text is guaranteed to match the schema
                .defaultOptions(AnthropicChatOptions.builder()
                        .outputSchema(new BeanOutputConverter<>(RecipeValidationAiDTO.class).getJsonSchema()))
                .build();
    }

    @Bean
    public ChatClient imageAnalysisChatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem(imageAnalysisSystemPrompt)
                // Native structured output, the response text is guaranteed to match the schema
                .defaultOptions(AnthropicChatOptions.builder()
                        .model(imageAnalysisModel)
                        .maxTokens(IMAGE_ANALYSIS_MAX_OUTPUT_TOKENS)
                        .outputSchema(new BeanOutputConverter<>(ImageAnalysisAiDTO.class).getJsonSchema()))
                .build();
    }
}
