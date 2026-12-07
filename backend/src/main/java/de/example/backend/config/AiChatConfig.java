package de.example.backend.config;

import de.example.backend.service.chat.advisor.CurrentViewAdvisor;
import de.example.backend.service.chat.advisor.ImageAnalysisAdvisor;
import de.example.backend.service.chat.tool.RecipeTools;
import de.example.backend.service.chat.tool.UnitTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
public class AiChatConfig {

    private final int MAX_MESSAGES_IN_MEMORY = 200;

    @Value("classpath:prompts/mate.md")
    private Resource systemPrompt;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(MAX_MESSAGES_IN_MEMORY)
                .build();
    }

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder builder, ChatMemory chatMemory,
            UnitTools unitTools, RecipeTools recipeTools
    ) {
        return builder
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
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .order(ToolCallingAdvisor.DEFAULT_ORDER + 100) // high order => runs late
                                .build())
                // Tools (can be called by the LLM)
                .defaultTools(
                        unitTools,
                        recipeTools)
                .build();
    }
}
