package com.futuraassistant.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * ChatSession represents a saved conversation, including persona and message history.
 */
public class ChatSession {

    private final String id;
    private String title;
    private Personality persona;
    private final List<ChatMessage> messages = new ArrayList<>();
    private final String createdAt;

    public ChatSession(String title) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.persona = Personality.HELPFUL_ASSISTANT;
        this.createdAt = Instant.now().toString();
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Personality getPersona() {
        return persona;
    }

    public void setPersona(Personality persona) {
        this.persona = persona;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void addMessage(ChatMessage message) {
        messages.add(message);
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
