package com.albertstack.aichat.service;

import com.albertstack.aichat.dto.ChatChunk;
import com.albertstack.aichat.entity.Message;
import com.albertstack.aichat.repository.MessageRepository;
import com.albertstack.aichat.repository.TopicRepository;
import com.albertstack.aichat.util.SecurityUtils;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ChatClient noThinkChatClient;
    private final TopicRepository topicRepository;
    private final MessageRepository messageRepository;

    private static final int CONTEXT_WINDOW = 20;

    public ChatService(ChatClient chatClient,
                       @Qualifier("noThinkChatClient") ChatClient noThinkChatClient,
                       TopicRepository topicRepository,
                       MessageRepository messageRepository) {
        this.chatClient = chatClient;
        this.noThinkChatClient = noThinkChatClient;
        this.topicRepository = topicRepository;
        this.messageRepository = messageRepository;
    }

    public Flux<ChatChunk> chat(Long topicId, String userContent, boolean thinking, String image) {
        return SecurityUtils.getCurrentUserId()
                .flatMap(userId -> topicRepository.findByIdAndUserId(topicId, userId))
                .switchIfEmpty(Mono.error(new RuntimeException("话题不存在")))
                .flatMapMany(topic -> {
                    // 保存用户消息（如果有图片，一并保存）
                    Mono<Message> saveUser = image != null && !image.isBlank()
                            ? messageRepository.save(Message.createWithImage(topicId, "user", userContent, image))
                            : messageRepository.save(Message.create(topicId, "user", userContent));

                    return saveUser
                            .thenMany(messageRepository.findByTopicIdOrderByCreatedAtAsc(topicId))
                            .collectList()
                            .flatMapMany(history -> {
                                List<org.springframework.ai.chat.messages.Message> aiMessages =
                                        buildAiMessages(history);

                                ChatClient client = thinking ? chatClient : noThinkChatClient;

                                StringBuilder fullContent = new StringBuilder();
                                StringBuilder fullThinking = new StringBuilder();

                                return client.prompt()
                                        .messages(aiMessages)
                                        .stream()
                                        .chatResponse()
                                        .mapNotNull(chunk -> {
                                            Generation result = chunk.getResult();
                                            if (result == null || result.getOutput() == null)
                                                return null;

                                            Object thinkingObj = result.getMetadata().get("thinking");
                                            if (thinkingObj != null && !thinkingObj.toString().isEmpty()) {
                                                String t = thinkingObj.toString();
                                                fullThinking.append(t);
                                                return ChatChunk.thinking(t);
                                            }

                                            String text = result.getOutput().getText();
                                            if (text != null && !text.isEmpty()) {
                                                fullContent.append(text);
                                                return ChatChunk.content(text);
                                            }

                                            return null;
                                        })
                                        .doOnComplete(() -> {
                                            String thinkingText = fullThinking.isEmpty()
                                                    ? null : fullThinking.toString();
                                            messageRepository.save(
                                                    Message.create(topicId, "assistant",
                                                            fullContent.toString(), thinkingText)
                                            ).subscribe();
                                        });
                            });
                });
    }

    private List<org.springframework.ai.chat.messages.Message> buildAiMessages(
            List<Message> history) {
        List<Message> recent = history.size() > CONTEXT_WINDOW
                ? history.subList(history.size() - CONTEXT_WINDOW, history.size())
                : history;

        List<org.springframework.ai.chat.messages.Message> aiMessages = new ArrayList<>();

        for (Message msg : recent) {
            switch (msg.role()) {
                case "user" -> {
                    if (msg.image() != null && !msg.image().isBlank()) {
                        // 多模态消息：文字 + 图片
                        byte[] imageBytes = Base64.getDecoder().decode(msg.image());
                        var media = new Media(Media.Format.IMAGE_PNG,
                                new ByteArrayResource(imageBytes));
                        aiMessages.add(UserMessage.builder()
                                .text(msg.content())
                                .media(media)
                                .build());
                    } else {
                        aiMessages.add(new UserMessage(msg.content()));
                    }
                }
                case "assistant" -> aiMessages.add(new AssistantMessage(msg.content()));
            }
        }

        return aiMessages;
    }
}