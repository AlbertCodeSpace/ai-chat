package com.albertstack.aichat.service;

import com.albertstack.aichat.dto.AuthResponse;
import com.albertstack.aichat.dto.LoginRequest;
import com.albertstack.aichat.dto.RegisterRequest;
import com.albertstack.aichat.entity.User;
import com.albertstack.aichat.repository.UserRepository;
import com.albertstack.aichat.util.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public Mono<AuthResponse> register(RegisterRequest request) {
        return userRepository.findByUsername(request.username())
                .flatMap(existing -> Mono.<AuthResponse>error(
                        new RuntimeException("用户名已存在")))
                .switchIfEmpty(Mono.defer(() -> {
                    // 加密密码
                    String encodedPassword = passwordEncoder.encode(request.password());
                    User user = User.create(request.username(), encodedPassword);
                    return userRepository.save(user)
                            .map(saved -> {
                                // 生成 jwt token
                                String token = jwtUtil.generateToken(saved.id(), saved.username());
                                return new AuthResponse(token, saved.username());
                            });
                }));
    }

    public Mono<AuthResponse> login(LoginRequest request) {
        return userRepository.findByUsername(request.username())
                .filter(user -> passwordEncoder.matches(request.password(), user.password()))
                .map(user -> {
                    // 生成 jwt token
                    String token = jwtUtil.generateToken(user.id(), user.username());
                    return new AuthResponse(token, user.username());
                })
                .switchIfEmpty(Mono.error(new RuntimeException("用户名或密码错误")));
    }
}