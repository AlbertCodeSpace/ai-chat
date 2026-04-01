package com.albertstack.aichat.controller;

import com.albertstack.aichat.common.ResultCode;
import com.albertstack.aichat.dto.RegisterRequest;
import com.albertstack.aichat.dto.TopicRequest;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;

import static com.albertstack.aichat.util.ApiTest.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class TopicControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private DatabaseClient databaseClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        // 截断所有关联表
        databaseClient.sql("SET REFERENTIAL_INTEGRITY FALSE").then().block();
        databaseClient.sql("TRUNCATE TABLE MESSAGES RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE TOPICS RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE USERS RESTART IDENTITY").then().block();
        databaseClient.sql("SET REFERENTIAL_INTEGRITY TRUE").then().block();

        // 注册测试用户，通过原始请求提取 token（verify 用于校验，不返回值）
        byte[] body = webTestClient.post()
                .uri("/api/auth/register")
                .bodyValue(new RegisterRequest("Albert", "ps123456"))
                .exchange()
                .expectStatus().isEqualTo(200)
                .expectBody(byte[].class)
                .returnResult().getResponseBody();
        token = objectMapper.readTree(body).get("data").get("token").asString();
    }

    @Test
    void createTopic_shouldReturnNewTopic() {
        of(webTestClient).post("/api/topics", new TopicRequest("我的第一个话题"))
                .withToken(token)
                .verify(
                        eq("code", ResultCode.SUCCESS.getCode()),
                        eq("data.title", "我的第一个话题"),
                        notNull("data.id")
                );
    }

    @Test
    void listTopics_shouldReturnUserTopics() {
        of(webTestClient).post("/api/topics", new TopicRequest("话题一"))
                .withToken(token).verify(eq("code", ResultCode.SUCCESS.getCode()));
        of(webTestClient).post("/api/topics", new TopicRequest("话题二"))
                .withToken(token).verify(eq("code", ResultCode.SUCCESS.getCode()));

        of(webTestClient).get("/api/topics")
                .withToken(token)
                .verify(
                        eq("code", ResultCode.SUCCESS.getCode()),
                        size("data", 2)
                );
    }

    @Test
    void deleteTopic_shouldRemoveTopic() throws Exception {
        // 创建话题，通过原始请求提取 topicId
        byte[] createBody = webTestClient.post()
                .uri("/api/topics")
                .header("Authorization", "Bearer " + token)
                .bodyValue(new TopicRequest("待删除话题"))
                .exchange()
                .expectBody(byte[].class)
                .returnResult().getResponseBody();
        long topicId = objectMapper.readTree(createBody).get("data").get("id").asLong();

        // 删除话题
        of(webTestClient).delete("/api/topics/" + topicId)
                .withToken(token)
                .verify(eq("code", ResultCode.SUCCESS.getCode()));

        // 验证已删除
        of(webTestClient).get("/api/topics")
                .withToken(token)
                .verify(size("data", 0));
    }

    @Test
    void topicAccess_withoutToken_shouldReturn401() {
        of(webTestClient).get("/api/topics")
                .expectStatus(401)
                .verify();
    }

    @Test
    void topicAccess_differentUser_shouldNotSeeOtherTopics() throws Exception {
        of(webTestClient).post("/api/topics", new TopicRequest("用户A的话题"))
                .withToken(token).verify(eq("code", ResultCode.SUCCESS.getCode()));

        // 注册另一个用户，提取 token
        byte[] otherBody = webTestClient.post()
                .uri("/api/auth/register")
                .bodyValue(new RegisterRequest("Macy", "ps123456"))
                .exchange()
                .expectBody(byte[].class)
                .returnResult().getResponseBody();
        String otherToken = objectMapper.readTree(otherBody).get("data").get("token").asString();

        of(webTestClient).get("/api/topics")
                .withToken(otherToken)
                .verify(
                        eq("code", ResultCode.SUCCESS.getCode()),
                        size("data", 0)
                );
    }
}