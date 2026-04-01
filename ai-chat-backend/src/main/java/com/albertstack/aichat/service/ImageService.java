package com.albertstack.aichat.service;

import com.albertstack.aichat.dto.ChatChunk;
import com.albertstack.aichat.entity.Message;
import com.albertstack.aichat.repository.MessageRepository;
import com.albertstack.aichat.repository.TopicRepository;
import com.albertstack.aichat.util.SecurityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

@Service
public class ImageService {

    private final WebClient webClient;
    private final TopicRepository topicRepository;
    private final MessageRepository messageRepository;
    private final String imageModel;

    public ImageService(@Value("${spring.ai.ollama.base-url}") String baseUrl,
                        @Value("${ai.model.image}") String imageModel,
                        TopicRepository topicRepository,
                        MessageRepository messageRepository) {
        // 图片 base64 约 1MB，需要通过 exchangeStrategies 调大缓冲区（默认 256KB）
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .exchangeStrategies(ExchangeStrategies.builder()
                        .codecs(config -> config.defaultCodecs()
                                .maxInMemorySize(10 * 1024 * 1024))
                        .build())
                .build();
        this.imageModel = imageModel;
        this.topicRepository = topicRepository;
        this.messageRepository = messageRepository;
    }

    public Flux<ChatChunk> generateImage(Long topicId, String prompt) {
        return SecurityUtils.getCurrentUserId()
                .flatMap(userId -> topicRepository.findByIdAndUserId(topicId, userId))
                .switchIfEmpty(Mono.error(new RuntimeException("话题不存在")))
                .flatMapMany(topic ->
                        // 保存用户的提示词消息
                        messageRepository.save(Message.create(topicId, "user", prompt))
                                .thenMany(Flux.concat(
                                        // 先推送状态提示
                                        Flux.just(ChatChunk.content("正在生成图片，请稍候...")),
                                        // 生成图片并保存
                                        callOllamaImageApi(prompt)
                                                .flatMap(imageBase64 ->
                                                        messageRepository.save(
                                                                Message.createWithImage(topicId, "assistant", "", imageBase64)
                                                        )
                                                )
                                                .map(msg -> ChatChunk.image(msg.image()))
                                                .flux()
                                ))
                );
    }

    private Mono<String> callOllamaImageApi(String prompt) {
        return webClient.post()
                .uri("/api/generate")
                .bodyValue(Map.of(
                        "model", imageModel,
                        "prompt", prompt,
                        "stream", false
                ))
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    Object image = response.get("image");
                    if (image == null || image.toString().isBlank()) {
                        throw new RuntimeException("图像生成失败：模型未返回图片");
                    }
                    return image.toString();
                });
    }
}