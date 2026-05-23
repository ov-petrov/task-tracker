package com.oleg.demo.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class SpringAiChatGateway implements AiChatGateway {

    private final AiModelProperties properties;
    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;

    public SpringAiChatGateway(AiModelProperties properties,
                               ObjectProvider<ChatClient.Builder> chatClientBuilderProvider) {
        this.properties = properties;
        this.chatClientBuilderProvider = chatClientBuilderProvider;
    }

    @Override
    public String ask(String systemPrompt, String contextBlock, String userMessage) {
        if (!properties.configured()) {
            throw new IllegalStateException("AI model URL and API key are not configured.");
        }

        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder == null) {
            throw new IllegalStateException("Spring AI chat model is not configured.");
        }

        String composedUserMessage = composeUserMessage(contextBlock, userMessage);

        return builder.build()
                .prompt()
                .system(systemPrompt)
                .user(composedUserMessage)
                .call()
                .content();
    }

    private String composeUserMessage(String contextBlock, String userMessage) {
        if (contextBlock == null || contextBlock.isBlank()) {
            return userMessage;
        }

        return """
                Контекст пользователя:
                %s

                Новый запрос пользователя:
                %s
                """.formatted(contextBlock, userMessage);
    }
}
