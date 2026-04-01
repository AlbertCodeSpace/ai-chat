package com.albertstack.aichat.controller;

import com.albertstack.aichat.common.ResultCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import static com.albertstack.aichat.util.ApiTest.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class PingControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void ping_shouldReturnPong() {
        of(webTestClient)
                .get("/api/ping")
                .verify(
                        eq("code", ResultCode.SUCCESS.getCode()),
                        eq("message", ResultCode.SUCCESS.getMessage()),
                        eq("data", "pong")
                );
    }
}
