package com.albertstack.aichat.service;

import com.albertstack.aichat.dto.ChatChunk;
import com.albertstack.aichat.entity.Message;
import com.albertstack.aichat.entity.Topic;
import com.albertstack.aichat.entity.User;
import com.albertstack.aichat.repository.MessageRepository;
import com.albertstack.aichat.repository.TopicRepository;
import com.albertstack.aichat.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class ChatServiceTest {

    @Autowired
    private ChatService chatService;

    @Autowired
    private ImageService imageService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private DatabaseClient databaseClient;

    private Long userId;
    private Long topicId;

    @BeforeEach
    void setUp() {
        databaseClient.sql("SET REFERENTIAL_INTEGRITY FALSE").then().block();
        databaseClient.sql("TRUNCATE TABLE MESSAGES RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE TOPICS RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE USERS RESTART IDENTITY").then().block();
        databaseClient.sql("SET REFERENTIAL_INTEGRITY TRUE").then().block();

        User user = userRepository.save(User.create("Albert", "password")).block();
        userId = user.id();

        Topic topic = topicRepository.save(Topic.create(userId, "测试话题")).block();
        topicId = topic.id();
    }

    @Test
    void chat_withThinking_shouldReturnThinkingAndContent() {
        var auth = new UsernamePasswordAuthenticationToken(userId, null, List.of());

        Flux<ChatChunk> responseStream = chatService.chat(topicId, "1+1等于几？", true, null)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));

        StringBuilder thinkingText = new StringBuilder();
        StringBuilder contentText = new StringBuilder();

        StepVerifier.create(responseStream)
                .thenConsumeWhile(chunk -> {
                    if ("thinking".equals(chunk.type())) thinkingText.append(chunk.text());
                    else if ("content".equals(chunk.type())) contentText.append(chunk.text());
                    return true;
                })
                .verifyComplete();

        assertFalse(thinkingText.isEmpty(), "开启思考模式应返回思考过程");
        assertFalse(contentText.isEmpty(), "应返回回复内容");
        log.info(" ✅ 思考模式：思考过程 + 回复内容均已返回");
    }

    @Test
    void chat_withoutThinking_shouldReturnContentOnly() {
        var auth = new UsernamePasswordAuthenticationToken(userId, null, List.of());

        Flux<ChatChunk> responseStream = chatService.chat(topicId, "你好，请说'测试成功'", false, null)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));

        StringBuilder contentText = new StringBuilder();
        boolean[] hasThinking = {false};

        StepVerifier.create(responseStream)
                .thenConsumeWhile(chunk -> {
                    if ("thinking".equals(chunk.type())) hasThinking[0] = true;
                    if ("content".equals(chunk.type())) contentText.append(chunk.text());
                    return true;
                })
                .verifyComplete();

        assertFalse(contentText.isEmpty(), "应返回回复内容");
        assertFalse(hasThinking[0], "关闭思考模式不应返回思考过程");
        log.info(" ✅ 非思考模式：仅返回回复内容");
    }

    @Test
    void chat_withImage_shouldAnalyzeImage() {
        var auth = new UsernamePasswordAuthenticationToken(userId, null, List.of());

        // 先用图像生成模型生成一张真实图片作为测试素材
        String imageBase64 = imageService.generateImage(topicId, "a red apple")
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                .filter(chunk -> "image".equals(chunk.type()))
                .map(ChatChunk::text)
                .next()
                .block();
        log.info("已生成测试图片（{} 字符），用于图像分析测试", imageBase64.length());

        Flux<ChatChunk> responseStream = chatService.chat(
                topicId, "请用中文描述这张图片的内容", false, imageBase64
        ).contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));

        StringBuilder contentText = new StringBuilder();

        StepVerifier.create(responseStream)
                .thenConsumeWhile(chunk -> {
                    if ("content".equals(chunk.type())) contentText.append(chunk.text());
                    return true;
                })
                .verifyComplete();

        assertFalse(contentText.isEmpty(), "图像分析应返回描述内容");
        log.info("图像分析回复: {}", contentText);
        log.info(" ✅ 图像分析成功");

        // 验证用户消息包含图片
        // 消息顺序：[0]图片生成的 user prompt, [1]生成的图片, [2]图像分析的 user(含图片), [3]分析回复
        List<Message> messages = messageRepository
                .findByTopicIdOrderByCreatedAtAsc(topicId)
                .collectList().block();

        Message analyzeUserMsg = messages.stream()
                .filter(m -> "user".equals(m.role()) && m.image() != null)
                .findFirst().orElse(null);
        assertNotNull(analyzeUserMsg, "应有一条包含图片的用户消息");
        log.info(" ✅ 用户图片已持久化");
    }

    @Test
    void chat_withInvalidTopic_shouldError() {
        var auth = new UsernamePasswordAuthenticationToken(userId, null, List.of());

        Flux<ChatChunk> responseStream = chatService.chat(99999L, "你好", false, null)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));

        StepVerifier.create(responseStream)
                .expectError(RuntimeException.class)
                .verify();
        log.info(" ✅ 无效 topicId 正确抛出异常");
    }
}