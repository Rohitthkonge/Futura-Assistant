package com.futuraassistant.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.futuraassistant.model.Personality;
import com.google.gson.Gson;

/**
 * OllamaService handles chat completions using the Ollama local API.
 * Connects to Ollama running at localhost:11434 with phi3 model.
 */
public class OllamaService {

    private static final String OLLAMA_URL = "http://localhost:11434/api/chat";
    private static final String MODEL = System.getenv().getOrDefault("OLLAMA_MODEL", "phi3:latest");
    private static final int MAX_RETRIES = 3;
    private final Gson gson = new Gson();
    private final HttpClient httpClient;

    public OllamaService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    /**
     * Requests a chat completion from the Ollama service.
     * 
     * @param userInput the user's input message
     * @param personality the personality/system prompt
     * @return the assistant's response
     * @throws IOException if there's a network error
     * @throws InterruptedException if the request is interrupted
     */
    public String requestChatCompletion(String userInput, Personality personality) throws IOException, InterruptedException {
        Map<String, Object> payload = new HashMap<>();
        payload.put("model", MODEL);
        payload.put("messages", buildMessages(userInput, personality));
        payload.put("stream", false);
        payload.put("temperature", 0.85);

        String body = gson.toJson(payload);
        IOException lastException = null;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(OLLAMA_URL))
                        .timeout(Duration.ofSeconds(120))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                
                if (response.statusCode() >= 400) {
                    throw new IOException("Ollama error " + response.statusCode() + ": " + response.body());
                }
                
                ChatResponse chatResponse = gson.fromJson(response.body(), ChatResponse.class);
                if (chatResponse == null || chatResponse.message == null || chatResponse.message.content == null) {
                    throw new IOException("Empty response from Ollama API.");
                }
                
                return chatResponse.message.content.trim();
            } catch (IOException | InterruptedException ex) {
                lastException = ex instanceof IOException ? (IOException) ex : new IOException(ex);
                if (attempt == MAX_RETRIES) {
                    throw lastException;
                }
                Thread.sleep(1000L * attempt);
            }
        }
        throw lastException != null ? lastException : new IOException("Unknown Ollama error.");
    }

    /**
     * Ollama does not support audio transcription. This method returns an empty string.
     * For voice input, consider using a separate speech-to-text service or removing voice features.
     * 
     * @param filePath the path to the audio file (not used)
     * @return empty string
     */
    public String transcribeAudio(Path filePath) throws IOException, InterruptedException {
        // Ollama does not provide transcription capabilities.
        // Voice input would require a separate STT service.
        return "";
    }

    private List<Map<String, String>> buildMessages(String userInput, Personality personality) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", personality.getSystemPrompt()));
        messages.add(Map.of("role", "user", "content", userInput));
        return messages;
    }

    private static class ChatResponse {
        Message message;
    }

    private static class Message {
        String content;
    }
}
