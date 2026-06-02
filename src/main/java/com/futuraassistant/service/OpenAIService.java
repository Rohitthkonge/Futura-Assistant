package com.futuraassistant.service;

import com.futuraassistant.model.Personality;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAIService handles chat completions, audio transcription, and retry-safe API calls.
 */
public class OpenAIService {

    private static final String CHAT_URL = "https://api.openai.com/v1/chat/completions";
    private static final String TRANSCRIPTION_URL = "https://api.openai.com/v1/audio/transcriptions";
    private static final int MAX_RETRIES = 3;
    private final Gson gson = new Gson();
    private final HttpClient httpClient;

    public OpenAIService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    public String getApiKey() {
        return System.getenv("OPENAI_API_KEY");
    }

    public String requestChatCompletion(String userInput, Personality personality) throws IOException, InterruptedException {
        String apiKey = getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("OpenAI API key not found. Set OPENAI_API_KEY in the environment.");
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("model", "gpt-3.5-turbo");
        payload.put("temperature", 0.85);
        payload.put("top_p", 0.95);
        payload.put("messages", buildMessages(userInput, personality));

        String body = gson.toJson(payload);
        IOException lastException = null;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(CHAT_URL))
                        .timeout(Duration.ofSeconds(60))
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (response.statusCode() >= 400) {
                    throw new IOException("OpenAI error " + response.statusCode() + ": " + response.body());
                }
                ChatResponse chatResponse = gson.fromJson(response.body(), ChatResponse.class);
                if (chatResponse == null || chatResponse.choices == null || chatResponse.choices.isEmpty()) {
                    throw new IOException("Empty response from OpenAI API.");
                }
                return chatResponse.choices.get(0).message.content.trim();
            } catch (IOException | InterruptedException ex) {
                lastException = ex instanceof IOException ? (IOException) ex : new IOException(ex);
                if (attempt == MAX_RETRIES) {
                    throw lastException;
                }
                Thread.sleep(1000L * attempt);
            }
        }
        throw lastException != null ? lastException : new IOException("Unknown OpenAI error.");
    }

    public String transcribeAudio(Path filePath) throws IOException, InterruptedException {
        String apiKey = getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("OpenAI API key not found. Set OPENAI_API_KEY in the environment.");
        }

        String boundary = "----FuturaBoundary" + System.currentTimeMillis();
        byte[] multipart = buildMultipartBody(filePath, boundary);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(TRANSCRIPTION_URL))
                .timeout(Duration.ofSeconds(120))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(multipart))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() >= 400) {
            throw new IOException("OpenAI transcription error " + response.statusCode() + ": " + response.body());
        }
        TranscriptionResponse transcription = gson.fromJson(response.body(), TranscriptionResponse.class);
        return transcription != null ? transcription.text.trim() : "";
    }

    private List<Map<String, String>> buildMessages(String userInput, Personality personality) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", personality.getSystemPrompt()));
        messages.add(Map.of("role", "user", "content", userInput));
        return messages;
    }

    private byte[] buildMultipartBody(Path filePath, String boundary) throws IOException {
        String lineBreak = "\r\n";
        StringBuilder builder = new StringBuilder();
        builder.append("--").append(boundary).append(lineBreak);
        builder.append("Content-Disposition: form-data; name=\"model\"" + lineBreak + lineBreak);
        builder.append("whisper-1").append(lineBreak);
        builder.append("--").append(boundary).append(lineBreak);
        builder.append("Content-Disposition: form-data; name=\"file\"; filename=\"").append(filePath.getFileName()).append("\"" + lineBreak);
        builder.append("Content-Type: audio/wav").append(lineBreak).append(lineBreak);

        byte[] header = builder.toString().getBytes(StandardCharsets.UTF_8);
        byte[] fileBytes = Files.readAllBytes(filePath);
        byte[] footer = (lineBreak + "--" + boundary + "--" + lineBreak).getBytes(StandardCharsets.UTF_8);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(header);
        output.write(fileBytes);
        output.write(footer);
        return output.toByteArray();
    }

    private static class ChatResponse {
        List<Choice> choices;
    }

    private static class Choice {
        Message message;
    }

    private static class Message {
        String content;
    }

    private static class TranscriptionResponse {
        String text;
    }
}
