package com.albertstack.aichat.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Table("TOPICS")
public record Topic(
        @Id Long id,
        Long userId,
        String title,
        LocalDateTime createdAt
) {
    public static Topic create(Long userId, String title) {
        return new Topic(null, userId, title, LocalDateTime.now());
    }
}