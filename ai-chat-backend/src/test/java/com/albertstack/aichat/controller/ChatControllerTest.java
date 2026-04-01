package com.albertstack.aichat.controller;

import com.albertstack.aichat.dto.ChatRequest;
import com.albertstack.aichat.dto.ImageRequest;
import com.albertstack.aichat.dto.RegisterRequest;
import com.albertstack.aichat.dto.TopicRequest;
import com.albertstack.aichat.common.ResultCode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;

import static com.albertstack.aichat.util.ApiTest.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "120000")
class ChatControllerTest {

    private static final Logger log = LoggerFactory.getLogger("ApiTest");

    @Autowired
    private WebTestClient originalWebTestClient;

    @Autowired
    private DatabaseClient databaseClient;

    private WebTestClient webTestClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private String token;
    private Long topicId;

    @BeforeEach
    void setUp() throws Exception {
        // 调大 WebTestClient 缓冲区（图片响应约 1MB）
        webTestClient = originalWebTestClient.mutate()
                .codecs(config -> config.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();

        databaseClient.sql("SET REFERENTIAL_INTEGRITY FALSE").then().block();
        databaseClient.sql("TRUNCATE TABLE MESSAGES RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE TOPICS RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE USERS RESTART IDENTITY").then().block();
        databaseClient.sql("SET REFERENTIAL_INTEGRITY TRUE").then().block();

        byte[] authBody = webTestClient.post()
                .uri("/api/auth/register")
                .bodyValue(new RegisterRequest("Albert", "ps123456"))
                .exchange()
                .expectBody(byte[].class).returnResult().getResponseBody();
        token = objectMapper.readTree(authBody).get("data").get("token").asString();

        byte[] topicBody = webTestClient.post()
                .uri("/api/topics")
                .header("Authorization", "Bearer " + token)
                .bodyValue(new TopicRequest("聊天测试话题"))
                .exchange()
                .expectBody(byte[].class).returnResult().getResponseBody();
        topicId = objectMapper.readTree(topicBody).get("data").get("id").asLong();
    }

    @Test
    void chat_shouldReturnSSEStream() {
        log.info("---------- POST /api/chat（SSE 流式） ----------");

        webTestClient.post()
                .uri("/api/chat")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ChatRequest(topicId, "你好，用一句话回答", false, null))
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
                .expectBody(String.class)
                .consumeWith(result -> {
                    String body = result.getResponseBody();
                    log.info("SSE 响应内容: {}", body);

                    if (body != null && !body.isBlank()) {
                        log.info("  ✅ AI 返回了有效内容（长度: {} 字符）", body.length());
                    } else {
                        log.error("  ❌ AI 未返回任何内容");
                        fail("AI 应该返回有效内容");
                    }
                });
    }

    @Test
    void chat_withoutToken_shouldReturn401() {
        of(webTestClient).post("/api/chat", new ChatRequest(topicId, "你好", false, null))
                .expectStatus(401)
                .verify();
    }

    @Test
    void generateImage_shouldReturnSSEWithImage() {
        log.info("---------- POST /api/image/generate（SSE 流式） ----------");

        webTestClient.post()
                .uri("/api/image/generate")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ImageRequest(topicId, "a blue sky"))
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
                .expectBody(String.class)
                .consumeWith(result -> {
                    String body = result.getResponseBody();
                    assertNotNull(body, "应有 SSE 响应");
                    assertTrue(body.contains("\"type\":\"image\""), "应包含 image 类型的 chunk");
                    log.info("  ✅ 图片生成 SSE 流返回成功（长度: {} 字符）", body.length());
                });
    }

    @Test
    void generateImage_withoutToken_shouldReturn401() {
        webTestClient.post()
                .uri("/api/image/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ImageRequest(topicId, "a blue sky"))
                .exchange()
                .expectStatus().isUnauthorized();
    }
}