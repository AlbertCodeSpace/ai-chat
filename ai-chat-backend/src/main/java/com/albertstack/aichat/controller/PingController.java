package com.albertstack.aichat.controller;

import com.albertstack.aichat.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class PingController {

    @GetMapping("/api/ping")
    public Mono<ApiResponse<String>> ping() {
        return Mono.just(ApiResponse.success("pong"));
    }

}
