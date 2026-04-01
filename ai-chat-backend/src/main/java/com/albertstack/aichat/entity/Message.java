package com.albertstack.aichat.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Table("MESSAGES")
public record Message(
        @Id Long id,
        Long topicId,
        String role,
        String content,
        String thinking,
        String image,
        LocalDateTime createdAt
) {
    public static Message create(Long topicId, String role, String content) {
        return new Message(null, topicId, role, content, null, null, LocalDateTime.now());
    }

    public static Message create(Long topicId, String role, String content, String thinking) {
        return new Message(null, topicId, role, content, thinking, null, LocalDateTime.now());
    }

    public static Message createWithImage(Long topicId, String role, String content, String image) {
        return new Message(null, topicId, role, content, null, image, LocalDateTime.now());
    }
}