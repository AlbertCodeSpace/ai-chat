package com.albertstack.aichat.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Table("USERS")
public record User(
        @Id Long id,
        String username,
        String password,
        LocalDateTime createdAt) {
    public static User create(String username, String password) {
        return new User(null, username, password, LocalDateTime.now());
    }
}
