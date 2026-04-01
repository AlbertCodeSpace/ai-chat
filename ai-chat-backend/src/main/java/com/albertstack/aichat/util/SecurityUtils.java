package com.albertstack.aichat.util;

import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Mono;

import java.util.Objects;

public class SecurityUtils {

    private SecurityUtils() {}

    /**
     * 从响应式安全上下文中提取当前用户 ID
     * @return 包含当前用户 ID 的 Mono，如果没有认证信息则 Mono 为空
     */
    public static Mono<Long> getCurrentUserId() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> (Long) Objects.requireNonNull(Objects.requireNonNull(ctx.getAuthentication()).getPrincipal()));
    }

}