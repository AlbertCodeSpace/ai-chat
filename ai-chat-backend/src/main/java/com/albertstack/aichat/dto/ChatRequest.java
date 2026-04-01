package com.albertstack.aichat.dto;

public record ChatRequest(Long topicId, String content, boolean thinking, String image) {}