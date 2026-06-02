package com.futuraassistant.controller;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import javax.sound.sampled.LineUnavailableException;
import javax.swing.SwingWorker;

import com.futuraassistant.model.ChatModel;
import com.futuraassistant.model.ChatSession;
import com.futuraassistant.model.Personality;
import com.futuraassistant.service.OllamaService;
import com.futuraassistant.service.SessionStorage;
import com.futuraassistant.service.VoiceService;
import com.futuraassistant.ui.MainView;
import com.futuraassistant.ui.SettingsDialog;

/**
 * ChatController binds model and view events and coordinates Ollama requests and storage.
 */
public class ChatController {

    private final ChatModel model;
    private final MainView view;
    private final OllamaService ollamaService;
    private final SessionStorage storage;
    private final VoiceService voiceService;
    private boolean recording = false;
    private boolean voiceOutputEnabled = true;

    public ChatController(ChatModel model,
                          MainView view,
                          OllamaService ollamaService,
                          SessionStorage storage,
                          VoiceService voiceService) {
        this.model = model;
        this.view = view;
        this.ollamaService = ollamaService;
        this.storage = storage;
        this.voiceService = voiceService;

        bindEvents();
        loadSavedSessions();
        refreshView();
    }

    private void bindEvents() {
        view.bindSendAction(e -> sendMessage());
        view.bindNewSessionAction(e -> createNewSession());
        view.bindRecordAction(e -> toggleRecording());
        view.bindSettingsAction(e -> showSettings());
        view.bindExportAction(e -> exportSession());
        view.bindSessionSelection(e -> selectSession(view.getSelectedSessionIndex()));
        view.bindInputEnter(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendMessage();
                }
            }
        });
    }

    private void loadSavedSessions() {
        try {
            List<ChatSession> loaded = storage.loadSessions();
            if (!loaded.isEmpty()) {
                model.replaceSessions(loaded);
            }
        } catch (IOException ex) {
            view.showError("Unable to load saved sessions: " + ex.getMessage());
        }
    }

    private void refreshView() {
        List<String> titles = model.getSessions().stream().map(ChatSession::getTitle).toList();
        view.updateSessionList(titles, model.getSessions().indexOf(model.getActiveSession()));
        view.renderMessages(model.getActiveSession().getMessages());
        view.setSelectedPersonality(model.getActiveSession().getPersona());
        view.setStatus("Ready for your next question.");
    }

    private void createNewSession() {
        String title = "Futura Chat " + (model.getSessions().size() + 1);
        ChatSession session = new ChatSession(title);
        model.addSession(session);
        saveCurrentSession();
        refreshView();
    }

    private void selectSession(int index) {
        if (index < 0 || index >= model.getSessions().size()) {
            return;
        }
        model.setActiveSession(index);
        view.renderMessages(model.getActiveSession().getMessages());
        view.setSelectedPersonality(model.getActiveSession().getPersona());
        view.setStatus("Selected " + model.getActiveSession().getTitle());
    }

    private void sendMessage() {
        String text = view.getUserInput();
        if (text.isBlank()) {
            return;
        }

        view.clearInput();
        model.addUserMessage(text);
        view.renderMessages(model.getActiveSession().getMessages());
        view.setLoading(true);
        view.setStatus("Thinking...");

        Personality currentPersona = model.getActiveSession().getPersona();
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                try {
                    return ollamaService.requestChatCompletion(text, currentPersona);
                } catch (IOException | InterruptedException ex) {
                    throw new RuntimeException(ex);
                }
            }

            @Override
            protected void done() {
                view.setLoading(false);
                try {
                    String answer = get();
                    model.addAssistantMessage(answer);
                    view.renderMessages(model.getActiveSession().getMessages());
                    view.setStatus("Assistant response received.");
                    saveCurrentSession();
                    if (voiceOutputEnabled) {
                        voiceService.speak(answer);
                    }
                } catch (Exception ex) {
                    view.showError("Futura was unable to respond: " + ex.getCause().getMessage());
                    view.setStatus("Response failed.");
                }
            }
        }.execute();
    }

    private void toggleRecording() {
        if (!recording) {
            startVoiceRecording();
        } else {
            stopVoiceRecording();
        }
    }

    private void startVoiceRecording() {
        try {
            voiceService.startRecording();
            recording = true;
            view.setStatus("Recording voice prompt... press Voice again to stop.");
        } catch (LineUnavailableException | IOException ex) {
            view.showError("Unable to start voice recording: " + ex.getMessage());
        }
    }

    private void stopVoiceRecording() {
        try {
            voiceService.stopRecording();
            recording = false;
            view.setStatus("Transcribing voice prompt...");
            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    return voiceService.transcribeLastRecording();
                }

                @Override
                protected void done() {
                    try {
                        String transcript = get();
                        if (transcript.isBlank()) {
                            view.setStatus("No transcribable voice input was found.");
                            return;
                        }
                        view.setStatus("Voice transcription completed.");
                        model.addUserMessage(transcript);
                        view.renderMessages(model.getActiveSession().getMessages());
                        saveCurrentSession();
                    } catch (Exception ex) {
                        view.showError("Voice transcription failed: " + ex.getCause().getMessage());
                        view.setStatus("Transcription failed.");
                    }
                }
            }.execute();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            view.showError("Voice recording stop was interrupted.");
        }
    }

    private void showSettings() {
        SettingsDialog dialog = new SettingsDialog(view, model.getActiveSession().getPersona(), voiceOutputEnabled);
        dialog.setVisible(true);
        if (!dialog.isConfirmed()) {
            return;
        }
        Personality selected = dialog.getSelectedPersonality();
        voiceOutputEnabled = dialog.isVoiceOutputEnabled();
        model.getActiveSession().setPersona(selected);
        view.setSelectedPersonality(selected);
        saveCurrentSession();
    }

    private void exportSession() {
        Path destination = view.showExportDialog();
        if (destination == null) {
            return;
        }
        try {
            storage.exportSession(model.getActiveSession(), destination);
            view.setStatus("Session exported to " + destination.getFileName());
        } catch (IOException ex) {
            view.showError("Export failed: " + ex.getMessage());
        }
    }

    private void saveCurrentSession() {
        try {
            storage.saveSession(model.getActiveSession());
        } catch (IOException ex) {
            view.setStatus("Unable to save session: " + ex.getMessage());
        }
    }
}
