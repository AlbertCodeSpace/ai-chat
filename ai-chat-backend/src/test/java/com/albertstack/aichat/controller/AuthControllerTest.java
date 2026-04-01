package com.albertstack.aichat.controller;

import com.albertstack.aichat.common.ResultCode;
import com.albertstack.aichat.dto.LoginRequest;
import com.albertstack.aichat.dto.RegisterRequest;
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
class AuthControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private DatabaseClient databaseClient;

    @BeforeEach
    void setUp() {
        databaseClient.sql("SET REFERENTIAL_INTEGRITY FALSE").then().block();
        databaseClient.sql("TRUNCATE TABLE USERS RESTART IDENTITY").then().block();
        databaseClient.sql("SET REFERENTIAL_INTEGRITY TRUE").then().block();
    }

    @Test
    void register_shouldCreateUser() {
        of(webTestClient).post("/api/auth/register", new RegisterRequest("Albert", "ps123456"))
                .verify(
                        eq("code", ResultCode.SUCCESS.getCode()),
                        eq("data.username", "Albert"),
                        notNull("data.token")
                );
    }

    @Test
    void register_duplicateUsername_shouldFail() {
        of(webTestClient).post("/api/auth/register", new RegisterRequest("Albert", "ps123456"))
                .verify(eq("code", ResultCode.SUCCESS.getCode()));

        of(webTestClient).post("/api/auth/register", new RegisterRequest("Albert", "password"))
                .expectStatus(400)
                .verify(
                        eq("code", ResultCode.BAD_REQUEST.getCode()),
                        eq("message", "用户名已存在")
                );
    }

    @Test
    void login_withCorrectPassword_shouldSucceed() {
        of(webTestClient).post("/api/auth/register", new RegisterRequest("Macy", "ps123456"))
                .verify(eq("code", ResultCode.SUCCESS.getCode()));

        of(webTestClient).post("/api/auth/login", new LoginRequest("Macy", "ps123456"))
                .verify(
                        eq("code", ResultCode.SUCCESS.getCode()),
                        eq("data.username", "Macy"),
                        notNull("data.token")
                );
    }

    @Test
    void login_withWrongPassword_shouldFail() {
        of(webTestClient).post("/api/auth/register", new RegisterRequest("Macy", "ps123456"))
                .verify(eq("code", ResultCode.SUCCESS.getCode()));

        of(webTestClient).post("/api/auth/login", new LoginRequest("Macy", "password"))
                .expectStatus(400)
                .verify(
                        eq("code", ResultCode.BAD_REQUEST.getCode()),
                        eq("message", "用户名或密码错误")
                );
    }

    @Test
    void login_nonExistentUser_shouldFail() {
        of(webTestClient).post("/api/auth/login", new LoginRequest("nobody", "ps123456"))
                .expectStatus(400)
                .verify(eq("code", ResultCode.BAD_REQUEST.getCode()));
    }
}