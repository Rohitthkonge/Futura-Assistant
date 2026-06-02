package com.futuraassistant.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * ChatModel stores chat sessions and the currently active chat session.
 * It is responsible for updating the in-memory session list and message state.
 */
public class ChatModel {

    private final List<ChatSession> sessions = new ArrayList<>();
    private ChatSession activeSession;

    public ChatModel() {
        this.activeSession = new ChatSession("Futura Session");
        this.sessions.add(activeSession);
    }

    public List<ChatSession> getSessions() {
        return Collections.unmodifiableList(sessions);
    }

    public ChatSession getActiveSession() {
        return activeSession;
    }

    public void addSession(ChatSession session) {
        sessions.add(session);
        activeSession = session;
    }

    public void setActiveSession(int index) {
        if (index >= 0 && index < sessions.size()) {
            activeSession = sessions.get(index);
        }
    }

    public void addUserMessage(String content) {
        activeSession.addMessage(new ChatMessage("User", content));
    }

    public void addAssistantMessage(String content) {
        activeSession.addMessage(new ChatMessage("Assistant", content));
    }

    public Optional<ChatSession> findSessionByTitle(String title) {
        return sessions.stream().filter(x -> x.getTitle().equals(title)).findFirst();
    }

    public void replaceSessions(List<ChatSession> loadedSessions) {
        sessions.clear();
        sessions.addAll(loadedSessions);
        if (!sessions.isEmpty()) {
            activeSession = sessions.get(0);
        } else {
            activeSession = new ChatSession("Futura Session");
            sessions.add(activeSession);
        }
    }
}
