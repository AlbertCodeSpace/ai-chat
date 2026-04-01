package com.albertstack.aichat.config;

import com.albertstack.aichat.tool.DateTimeTool;
import com.albertstack.aichat.tool.MathTool;
import com.albertstack.aichat.tool.WebSearchTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class AiConfig {

    @Value("${ai.model.no-think}")
    private String noThinkModel;

    @Value("${ai.prompt.default}")
    private Resource defaultPrompt;

    @Value("${ai.prompt.no-think}")
    private Resource noThinkPrompt;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder,
                                 DateTimeTool dateTimeTool,
                                 MathTool mathTool,
                                 WebSearchTool webSearchTool) throws IOException {
        return builder
                .defaultSystem(defaultPrompt.getContentAsString(StandardCharsets.UTF_8))
                .defaultTools(dateTimeTool, mathTool, webSearchTool)
                .build();
    }

    @Bean
    public ChatClient noThinkChatClient(ChatClient.Builder builder,
                                        DateTimeTool dateTimeTool,
                                        MathTool mathTool,
                                        WebSearchTool webSearchTool) throws IOException {
        return builder
                .defaultSystem(noThinkPrompt.getContentAsString(StandardCharsets.UTF_8))
                .defaultTools(dateTimeTool, mathTool, webSearchTool)
                .defaultOptions(OllamaChatOptions.builder()
                        .model(noThinkModel)
                        .build())
                .build();
    }
}
