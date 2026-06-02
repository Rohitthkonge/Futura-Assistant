package com.futuraassistant.service;

import com.futuraassistant.model.ChatSession;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * SessionStorage saves and loads chat sessions from local storage.
 */
public class SessionStorage {

    private static final Path STORAGE_ROOT = Paths.get("chats");
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public SessionStorage() {
        try {
            Files.createDirectories(STORAGE_ROOT);
        } catch (IOException ignored) {
        }
    }

    public void saveSession(ChatSession session) throws IOException {
        Path file = STORAGE_ROOT.resolve(sanitizeFileName(session.getTitle()) + ".json");
        Files.writeString(file, gson.toJson(session), StandardCharsets.UTF_8);
    }

    public List<ChatSession> loadSessions() throws IOException {
        List<ChatSession> sessions = new ArrayList<>();
        if (!Files.exists(STORAGE_ROOT)) {
            return sessions;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(STORAGE_ROOT, "*.json")) {
            for (Path entry : stream) {
                String json = Files.readString(entry, StandardCharsets.UTF_8);
                ChatSession session = gson.fromJson(json, ChatSession.class);
                if (session != null) {
                    sessions.add(session);
                }
            }
        }
        return sessions;
    }

    public void exportSession(ChatSession session, Path destination) throws IOException {
        Files.writeString(destination, gson.toJson(session), StandardCharsets.UTF_8);
    }

    private String sanitizeFileName(String title) {
        return title.replaceAll("[^a-zA-Z0-9_\\- ]", "_").trim();
    }
}
