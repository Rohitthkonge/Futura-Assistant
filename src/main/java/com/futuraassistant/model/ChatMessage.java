package com.futuraassistant.model;

import java.time.Instant;

/**
 * ChatMessage represents a single message in the conversation.
 */
public class ChatMessage {

    private final String role;
    private final String content;
    private final String createdAt;

    public ChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
        this.createdAt = Instant.now().toString();
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
