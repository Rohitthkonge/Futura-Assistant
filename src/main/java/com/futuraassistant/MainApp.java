package com.futuraassistant;

import com.futuraassistant.controller.ChatController;
import com.futuraassistant.model.ChatModel;
import com.futuraassistant.service.OllamaService;
import com.futuraassistant.service.SessionStorage;
import com.futuraassistant.service.VoiceService;
import com.futuraassistant.ui.MainView;

import javax.swing.SwingUtilities;

/**
 * Entry point for the Futura Assistant desktop application.
 * Initializes the MVC components and starts the Swing UI.
 * Uses Ollama (localhost:11434) with phi3 model for chat completion.
 */
public class MainApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ChatModel model = new ChatModel();
            OllamaService ollamaService = new OllamaService();
            SessionStorage storage = new SessionStorage();
            VoiceService voiceService = new VoiceService(ollamaService);
            MainView view = new MainView();
            new ChatController(model, view, ollamaService, storage, voiceService);
            view.setVisible(true);
        });
    }
}
