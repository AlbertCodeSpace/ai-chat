package com.albertstack.aichat.controller;

import com.albertstack.aichat.common.ApiResponse;
import com.albertstack.aichat.dto.AuthResponse;
import com.albertstack.aichat.dto.LoginRequest;
import com.albertstack.aichat.dto.RegisterRequest;
import com.albertstack.aichat.service.UserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public Mono<ApiResponse<AuthResponse>> register(@RequestBody RegisterRequest request) {
        return userService.register(request).map(ApiResponse::success);
    }

    @PostMapping("/login")
    public Mono<ApiResponse<AuthResponse>> login(@RequestBody LoginRequest request) {
        return userService.login(request).map(ApiResponse::success);
    }
}