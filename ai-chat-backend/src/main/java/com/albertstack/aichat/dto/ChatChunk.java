package com.albertstack.aichat.dto;

public record ChatChunk(String type, String text) {
    public static ChatChunk thinking(String text) {
        return new ChatChunk("thinking", text);
    }

    public static ChatChunk content(String text) {
        return new ChatChunk("content", text);
    }

    public static ChatChunk image(String base64) {
        return new ChatChunk("image", base64);
    }
}