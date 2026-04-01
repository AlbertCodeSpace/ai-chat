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
import reactor.test.StepVerifier;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class ImageServiceTest {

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

        userId = userRepository.save(User.create("Albert", "password")).block().id();
        topicId = topicRepository.save(Topic.create(userId, "图片测试")).block().id();
    }

    @Test
    void generateImage_shouldReturnImageChunk() {
        var auth = new UsernamePasswordAuthenticationToken(userId, null, List.of());

        String[] imageBase64 = {null};

        StepVerifier.create(
                        imageService.generateImage(topicId, "a cute cat sitting on a desk")
                                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                )
                .thenConsumeWhile(chunk -> {
                    log.info("收到 chunk => type={}, text length={}", chunk.type(),
                            chunk.text() != null ? chunk.text().length() : 0);
                    if ("image".equals(chunk.type())) {
                        imageBase64[0] = chunk.text();
                    }
                    return true;
                })
                .verifyComplete();

        assertNotNull(imageBase64[0], "应收到 image 类型的 chunk");
        log.info("图片 base64 长度: {}", imageBase64[0].length());

        // 验证消息持久化
        List<Message> messages = messageRepository
                .findByTopicIdOrderByCreatedAtAsc(topicId)
                .collectList().block();

        assertEquals(2, messages.size(), "应有用户提示词和 AI 图片两条记录");
        assertEquals("user", messages.get(0).role());
        assertEquals("assistant", messages.get(1).role());
        assertNotNull(messages.get(1).image(), "AI 消息应包含图片");
        log.info(" ✅ 图片生成并持久化成功（图片大小: {} 字符）", messages.get(1).image().length());
    }
}