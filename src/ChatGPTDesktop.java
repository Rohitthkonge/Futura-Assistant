import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * ChatGPTDesktop implements a modern Java Swing-based desktop AI chat application.
 * It features:
 * - modern dark theme
 * - rounded UI components
 * - chat history sidebar
 * - typing animation for AI responses
 * - Ollama local API integration for chat (phi3 model)
 * - save/load chat sessions locally
 * - custom AI personalities
 */
public class ChatGPTDesktop extends JFrame {
    private static final String OLLAMA_API_URL = "http://localhost:11434/api/generate";
    private static final String OLLAMA_MODEL = System.getenv().getOrDefault("OLLAMA_MODEL", "phi3:latest");
    private static final String CHAT_SAVE_FOLDER = "chats";
    private static final Color BACKGROUND = new Color(18, 18, 20);
    private static final Color PANEL = new Color(28, 29, 34);
    private static final Color PANEL_ACCENT = new Color(45, 47, 56);
    private static final Color TEXT = new Color(220, 220, 230);
    private static final Color MUTED_TEXT = new Color(155, 155, 175);
    private static final Color ACCENT = new Color(95, 135, 255);
    private static final int CORNER_RADIUS = 20;

    private final DefaultListModel<String> historyListModel = new DefaultListModel<>();
    private final JList<String> historyList = new JList<>(historyListModel);
    private final JTextPane chatPane = new JTextPane();
    private final JTextField inputField = new JTextField();
    private final String inputPlaceholder = "Type your message here...";
    private final JButton sendButton = new JButton("Send");
    private final JButton voiceButton = new JButton("Voice");
    private final JComboBox<String> personaCombo = new JComboBox<>();
    private final JLabel statusLabel = new JLabel("Ready to chat");

    private ChatSession currentSession;
    private final List<ChatSession> sessions = new ArrayList<>();
    private boolean recordingVoice = false;
    private TargetDataLine microphoneLine;
    private File voiceTempFile;

    public ChatGPTDesktop() {
        setTitle("AI Chat Desktop");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 760);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        setBackground(BACKGROUND);
        initUI();
        loadChatHistory();
        createNewSession("New Chat");
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveCurrentSession();
                super.windowClosing(e);
            }
        });
    }

    private void initUI() {
        JPanel root = new RoundedPanel();
        root.setBackground(BACKGROUND);
        root.setLayout(new BorderLayout(16, 16));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));

        root.add(createSidebar(), BorderLayout.WEST);
        root.add(createMainArea(), BorderLayout.CENTER);

        add(root, BorderLayout.CENTER);
    }

    private JComponent createSidebar() {
        RoundedPanel sidebar = new RoundedPanel();
        sidebar.setBackground(PANEL);
        sidebar.setLayout(new BorderLayout(12, 12));
        sidebar.setPreferredSize(new Dimension(240, 0));

        JLabel title = createSectionTitle("Chat History");
        title.setBorder(new EmptyBorder(12, 16, 0, 16));
        sidebar.add(title, BorderLayout.NORTH);

        historyList.setBackground(new Color(26, 27, 32));
        historyList.setForeground(TEXT);
        historyList.setSelectionBackground(ACCENT);
        historyList.setSelectionForeground(Color.WHITE);
        historyList.setFixedCellHeight(50);
        historyList.setBorder(new EmptyBorder(10, 10, 10, 10));
        historyList.addListSelectionListener(this::onHistorySelected);
        sidebar.add(new JScrollPane(historyList), BorderLayout.CENTER);

        JPanel actionPanel = new JPanel();
        actionPanel.setOpaque(false);
        actionPanel.setLayout(new GridLayout(0, 1, 10, 10));
        JButton newChatButton = createAccentButton("New Chat");
        newChatButton.addActionListener(e -> createNewSession("Chat " + (sessions.size() + 1)));
        JButton saveButton = createAccentButton("Save Chat");
        saveButton.addActionListener(e -> saveCurrentSession());
        actionPanel.add(newChatButton);
        actionPanel.add(saveButton);
        sidebar.add(actionPanel, BorderLayout.SOUTH);

        return sidebar;
    }

    private JComponent createMainArea() {
        RoundedPanel panel = new RoundedPanel();
        panel.setBackground(PANEL);
        panel.setLayout(new BorderLayout(16, 16));
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel topBar = new JPanel(new BorderLayout(12, 12));
        topBar.setOpaque(false);
        topBar.add(createSectionTitle("AI Chat Interface"), BorderLayout.WEST);

        personaCombo.setModel(new DefaultComboBoxModel<>(new String[]{
                "Helpful Assistant",
                "Creative Storyteller",
                "Technical Mentor",
                "Friendly Companion"
        }));
        personaCombo.setBackground(PANEL_ACCENT);
        personaCombo.setForeground(TEXT);
        personaCombo.addActionListener(e -> updateStatus("Persona set to " + personaCombo.getSelectedItem()));
        topBar.add(personaCombo, BorderLayout.EAST);
        panel.add(topBar, BorderLayout.NORTH);

        chatPane.setEditable(false);
        chatPane.setOpaque(true);
        chatPane.setBackground(PANEL_ACCENT);
        chatPane.setForeground(TEXT);
        chatPane.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        chatPane.setBorder(new EmptyBorder(16, 16, 16, 16));
        JScrollPane chatScrollPane = new JScrollPane(chatPane);
        chatScrollPane.setBorder(new RoundedBorder(CORNER_RADIUS, new Color(55, 60, 80)));
        chatScrollPane.getViewport().setBackground(PANEL_ACCENT);
        chatScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        chatScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        panel.add(chatScrollPane, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new BorderLayout(12, 12));
        bottomBar.setOpaque(true);
        bottomBar.setBackground(PANEL);
        bottomBar.setBorder(new EmptyBorder(8, 0, 8, 0));
        bottomBar.setPreferredSize(new Dimension(0, 56));

        JLabel inputLabel = new JLabel("Message:");
        inputLabel.setForeground(MUTED_TEXT);
        inputLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        bottomBar.add(inputLabel, BorderLayout.WEST);

        inputField.setOpaque(true);
        inputField.setBackground(new Color(34, 35, 42));
        inputField.setPreferredSize(new Dimension(0, 40));
        inputField.setForeground(MUTED_TEXT);
        inputField.setBorder(new CompoundBorder(new RoundedBorder(CORNER_RADIUS, new Color(75, 82, 255)), new EmptyBorder(12, 14, 12, 14)));
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        inputField.setText(inputPlaceholder);
        inputField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (inputField.getText().equals(inputPlaceholder)) {
                    inputField.setText("");
                    inputField.setForeground(TEXT);
                }
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (inputField.getText().isBlank()) {
                    inputField.setText(inputPlaceholder);
                    inputField.setForeground(MUTED_TEXT);
                }
            }
        });
        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendCurrentMessage();
                }
            }
        });
        bottomBar.add(inputField, BorderLayout.CENTER);

        JPanel buttonGroup = new JPanel(new GridLayout(1, 2, 10, 0));
        buttonGroup.setOpaque(true);
        buttonGroup.setBackground(PANEL);
        buttonGroup.setPreferredSize(new Dimension(150, 40));
        sendButton.setBackground(ACCENT);
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 14));
        sendButton.setBorder(new RoundedBorder(CORNER_RADIUS, new Color(0, 0, 0, 0)));
        sendButton.addActionListener(e -> sendCurrentMessage());
        addHoverEffect(sendButton, ACCENT.darker(), ACCENT.brighter());

        voiceButton.setBackground(new Color(65, 72, 108));
        voiceButton.setForeground(Color.WHITE);
        voiceButton.setFocusPainted(false);
        voiceButton.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 14));
        voiceButton.setBorder(new RoundedBorder(CORNER_RADIUS, new Color(0, 0, 0, 0)));
        voiceButton.addActionListener(this::toggleVoiceRecording);
        addHoverEffect(voiceButton, new Color(55, 62, 95), new Color(85, 95, 155));

        buttonGroup.add(sendButton);
        buttonGroup.add(voiceButton);
        bottomBar.add(buttonGroup, BorderLayout.EAST);

        JPanel southContainer = new JPanel(new BorderLayout(8, 8));
        southContainer.setOpaque(true);
        southContainer.setBackground(PANEL_ACCENT);
        southContainer.setPreferredSize(new Dimension(0, 90));
        southContainer.add(bottomBar, BorderLayout.CENTER);
        statusLabel.setForeground(MUTED_TEXT);
        southContainer.add(statusLabel, BorderLayout.SOUTH);
        panel.add(southContainer, BorderLayout.SOUTH);

        return panel;
    }

    private void updateStatus(String status) {
        statusLabel.setText(status);
    }

    private JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 20));
        return label;
    }

    private JButton createAccentButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(new Color(60, 68, 126));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setBorder(new RoundedBorder(CORNER_RADIUS, new Color(0, 0, 0, 0)));
        addHoverEffect(button, new Color(52, 60, 112), new Color(85, 96, 150));
        return button;
    }

    private void addHoverEffect(JButton button, Color normal, Color hover) {
        button.setBackground(normal);
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(hover);
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(normal);
            }
        });
    }

    private void createNewSession(String title) {
        saveCurrentSession();
        ChatSession session = new ChatSession(title);
        sessions.add(session);
        currentSession = session;
        historyListModel.addElement(title);
        historyList.setSelectedIndex(historyListModel.size() - 1);
        refreshChatPane();
        updateStatus("Started new session");
    }

    private void onHistorySelected(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }
        int index = historyList.getSelectedIndex();
        if (index < 0 || index >= sessions.size()) {
            return;
        }
        currentSession = sessions.get(index);
        refreshChatPane();
        updateStatus("Loaded session: " + currentSession.title);
    }

    private void refreshChatPane() {
        chatPane.setText("");
        StyledDocument document = chatPane.getStyledDocument();
        Style userStyle = chatPane.addStyle("user", null);
        StyleConstants.setForeground(userStyle, new Color(170, 210, 255));
        StyleConstants.setBackground(userStyle, new Color(42, 57, 112));
        StyleConstants.setFontSize(userStyle, 16);
        StyleConstants.setLeftIndent(userStyle, 12);
        StyleConstants.setRightIndent(userStyle, 12);
        StyleConstants.setSpaceAbove(userStyle, 8);
        StyleConstants.setSpaceBelow(userStyle, 8);

        Style assistantStyle = chatPane.addStyle("assistant", null);
        StyleConstants.setForeground(assistantStyle, new Color(220, 220, 230));
        StyleConstants.setBackground(assistantStyle, new Color(38, 42, 53));
        StyleConstants.setFontSize(assistantStyle, 16);
        StyleConstants.setLeftIndent(assistantStyle, 12);
        StyleConstants.setRightIndent(assistantStyle, 12);
        StyleConstants.setSpaceAbove(assistantStyle, 8);
        StyleConstants.setSpaceBelow(assistantStyle, 8);

        try {
            for (ChatMessage message : currentSession.messages) {
                Style style = message.role.equals("User") ? userStyle : assistantStyle;
                document.insertString(document.getLength(), message.role + ":\n", style);
                document.insertString(document.getLength(), message.content + "\n\n", style);
            }
            autoScrollToBottom();
        } catch (BadLocationException ignored) {
        }
    }

    private void sendCurrentMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        addMessage("User", text);
        inputField.setText("");
        updateStatus("Thinking...");
        String persona = getPersonaPrompt();

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    return queryOllama(persona, text);
                } catch (Exception ex) {
                    return "Error: " + ex.getMessage();
                }
            }

            @Override
            protected void done() {
                try {
                    String aiResponse = get();
                    addMessage("Assistant", aiResponse);
                    animateText(aiResponse);
                    updateStatus("Response received");
                    saveCurrentSession();
                } catch (Exception ex) {
                    addMessage("Assistant", "Sorry, something went wrong.");
                    updateStatus("Failed to get response: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void animateText(String text) {
        StyledDocument document = chatPane.getStyledDocument();
        Style assistantStyle = chatPane.getStyle("assistant");
        try {
            chatPane.setText("");
            for (int i = 0; i < currentSession.messages.size() - 1; i++) {
                ChatMessage message = currentSession.messages.get(i);
                Style style = message.role.equals("User") ? chatPane.getStyle("user") : assistantStyle;
                document.insertString(document.getLength(), message.role + ":\n", style);
                document.insertString(document.getLength(), message.content + "\n\n", style);
            }
        } catch (BadLocationException ignored) {
        }

        Timer typingTimer = new Timer(18, null);
        final int[] index = {0};
        typingTimer.addActionListener(e -> {
            try {
                if (index[0] == 0) {
                    document.insertString(document.getLength(), "Assistant:\n", assistantStyle);
                }
                if (index[0] < text.length()) {
                    document.insertString(document.getLength(), String.valueOf(text.charAt(index[0])), assistantStyle);
                    index[0]++;
                    autoScrollToBottom();
                } else {
                    typingTimer.stop();
                    document.insertString(document.getLength(), "\n\n", assistantStyle);
                    autoScrollToBottom();
                }
            } catch (BadLocationException ex) {
                typingTimer.stop();
            }
        });
        typingTimer.start();
    }

    private void autoScrollToBottom() {
        SwingUtilities.invokeLater(() -> chatPane.setCaretPosition(chatPane.getDocument().getLength()));
    }

    private void addMessage(String role, String content) {
        ChatMessage message = new ChatMessage(role, content);
        currentSession.messages.add(message);
        refreshChatPane();
    }

    private String getPersonaPrompt() {
        String chosen = (String) personaCombo.getSelectedItem();
        if (chosen == null) {
            chosen = "Helpful Assistant";
        }
        return switch (chosen) {
            case "Creative Storyteller" -> "You are an imaginative storyteller who loves using rich metaphors and emotional language.";
            case "Technical Mentor" -> "You are a patient technical mentor who explains programming concepts with clarity.";
            case "Friendly Companion" -> "You are a warm, supportive friend who responds with kindness and optimism.";
            default -> "You are a helpful AI assistant that gives accurate answers and friendly guidance.";
        };
    }

    private String queryOllama(String personaPrompt, String userMessage) throws IOException, InterruptedException {
        String payload = buildOllamaPayload(personaPrompt, userMessage);
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(60))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_API_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .timeout(Duration.ofSeconds(120))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() >= 400) {
            throw new IOException("Ollama API error " + response.statusCode() + ": " + response.body());
        }
        return extractOllamaResponse(response.body());
    }

    private String buildOllamaPayload(String personaPrompt, String userMessage) {
        String combinedPrompt = escapeJson(personaPrompt) + "\\n\\nUser: " + escapeJson(userMessage);
        return "{"
                + "\"model\": \"" + OLLAMA_MODEL + "\","
                + "\"prompt\": \"" + combinedPrompt + "\","
                + "\"stream\": false,"
                + "\"temperature\": 0.85"
                + "}";
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private String extractOllamaResponse(String responseBody) {
        String needle = "\"response\": \"";
        int index = responseBody.indexOf(needle);
        if (index < 0) {
            return "Unable to parse Ollama response.";
        }
        int start = index + needle.length();
        int end = responseBody.lastIndexOf("\"");
        if (end <= start) {
            end = responseBody.length();
        }
        String content = responseBody.substring(start, end);
        return content.replaceAll("\\\\n", "\n").replaceAll("\\\\\"", "\"").trim();
    }



    private void saveCurrentSession() {
        if (currentSession == null) {
            return;
        }
        try {
            Files.createDirectories(Paths.get(CHAT_SAVE_FOLDER));
            Path file = Paths.get(CHAT_SAVE_FOLDER, sanitizeFileName(currentSession.title) + ".json");
            String json = currentSession.toJson();
            Files.writeString(file, json, StandardCharsets.UTF_8);
            updateStatus("Chat saved to " + file.toString());
            if (!historyListModel.contains(currentSession.title)) {
                historyListModel.addElement(currentSession.title);
            }
        } catch (IOException e) {
            updateStatus("Save failed: " + e.getMessage());
        }
    }

    private void loadChatHistory() {
        try {
            Path historyFolder = Paths.get(CHAT_SAVE_FOLDER);
            if (!Files.exists(historyFolder)) {
                return;
            }
            Files.list(historyFolder)
                    .filter(path -> path.toString().endsWith(".json"))
                    .forEach(path -> {
                        try {
                            String raw = Files.readString(path, StandardCharsets.UTF_8);
                            ChatSession session = ChatSession.fromJson(raw);
                            if (session != null) {
                                sessions.add(session);
                                historyListModel.addElement(session.title);
                            }
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }

    private String sanitizeFileName(String title) {
        return title.replaceAll("[^a-zA-Z0-9-_ ]", "_").trim();
    }

    private void toggleVoiceRecording(ActionEvent event) {
        if (!recordingVoice) {
            startRecordingVoice();
        } else {
            stopRecordingAndTranscribe();
        }
    }

    private void startRecordingVoice() {
        try {
            AudioFormat format = new AudioFormat(16000, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
            if (!AudioSystem.isLineSupported(info)) {
                throw new LineUnavailableException("Microphone not supported on this system.");
            }
            microphoneLine = (TargetDataLine) AudioSystem.getLine(info);
            microphoneLine.open(format);
            microphoneLine.start();
            voiceTempFile = File.createTempFile("voice_input", ".wav");
            AudioInputStream ais = new AudioInputStream(microphoneLine);
            new Thread(() -> {
                try (OutputStream out = new BufferedOutputStream(new FileOutputStream(voiceTempFile))) {
                    AudioSystem.write(ais, AudioFileFormat.Type.WAVE, out);
                } catch (IOException e) {
                    updateStatus("Voice capture error: " + e.getMessage());
                }
            }).start();
            recordingVoice = true;
            voiceButton.setText("Stop");
            updateStatus("Recording voice... Press stop when done.");
        } catch (Exception e) {
            updateStatus("Could not start voice input: " + e.getMessage());
        }
    }

    private void stopRecordingAndTranscribe() {
        if (microphoneLine != null) {
            microphoneLine.stop();
            microphoneLine.close();
        }
        recordingVoice = false;
        voiceButton.setText("Voice");
        updateStatus("Transcribing audio...");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    return transcribeVoice(voiceTempFile);
                } catch (Exception ex) {
                    return "";
                }
            }

            @Override
            protected void done() {
                try {
                    String transcription = get();
                    if (transcription.isBlank()) {
                        updateStatus("Voice transcription failed.");
                        return;
                    }
                    inputField.setText(transcription);
                    updateStatus("Voice input captured. Review text and press Send.");
                } catch (Exception ex) {
                    updateStatus("Voice transcription error: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private String transcribeVoice(File voiceFile) throws IOException, InterruptedException {
        // Ollama does not provide speech-to-text transcription.
        // Voice recording is kept for future STT integration or manual processing.
        return "";
    }

    private byte[] buildMultipartBody(File file, String boundary) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        String lineBreak = "\r\n";
        String fileName = file.getName();

        writeMultipartPart(output, boundary, "model", "whisper-1", lineBreak);
        writeMultipartPart(output, boundary, "file", file, fileName, "audio/wav", lineBreak);
        output.write(("--" + boundary + "--" + lineBreak).getBytes(StandardCharsets.UTF_8));
        return output.toByteArray();
    }

    private void writeMultipartPart(ByteArrayOutputStream output, String boundary, String name, String value, String lineBreak) throws IOException {
        output.write(("--" + boundary + lineBreak).getBytes(StandardCharsets.UTF_8));
        output.write(("Content-Disposition: form-data; name=\"" + name + "\"" + lineBreak + lineBreak).getBytes(StandardCharsets.UTF_8));
        output.write(value.getBytes(StandardCharsets.UTF_8));
        output.write(lineBreak.getBytes(StandardCharsets.UTF_8));
    }

    private void writeMultipartPart(ByteArrayOutputStream output, String boundary, String name, File file, String fileName, String mimeType, String lineBreak) throws IOException {
        output.write(("--" + boundary + lineBreak).getBytes(StandardCharsets.UTF_8));
        output.write(("Content-Disposition: form-data; name=\"" + name + "\"; filename=\"" + fileName + "\"" + lineBreak).getBytes(StandardCharsets.UTF_8));
        output.write(("Content-Type: " + mimeType + lineBreak + lineBreak).getBytes(StandardCharsets.UTF_8));
        try (FileInputStream fis = new FileInputStream(file)) {
            fis.transferTo(output);
        }
        output.write(lineBreak.getBytes(StandardCharsets.UTF_8));
    }

    private String parseTranscription(String body) {
        String needle = "\"text\": \"";
        int index = body.indexOf(needle);
        if (index < 0) {
            return "";
        }
        int start = index + needle.length();
        int end = body.indexOf("\"", start);
        if (end < 0) {
            end = body.length();
        }
        String text = body.substring(start, end);
        return text.replaceAll("\\\\n", "\n").replaceAll("\\\\\"", "\"");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ChatGPTDesktop app = new ChatGPTDesktop();
            app.setVisible(true);
        });
    }

    private static class ChatSession {
        String title;
        List<ChatMessage> messages = new ArrayList<>();
        String persona = "Helpful Assistant";

        ChatSession(String title) {
            this.title = title;
        }

        String toJson() {
            StringBuilder json = new StringBuilder();
            json.append("{\n");
            json.append("  \"title\": \"").append(title.replace("\"", "\\\"")).append("\",\n");
            json.append("  \"persona\": \"").append(persona.replace("\"", "\\\"")).append("\",\n");
            json.append("  \"messages\": [\n");
            for (int i = 0; i < messages.size(); i++) {
                ChatMessage message = messages.get(i);
                json.append("    {\"role\": \"").append(message.role).append("\", \"content\": \"")
                        .append(message.content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")).append("\"}");
                if (i < messages.size() - 1) {
                    json.append(",");
                }
                json.append("\n");
            }
            json.append("  ]\n");
            json.append("}\n");
            return json.toString();
        }

        static ChatSession fromJson(String json) {
            try {
                String title = parseJsonValue(json, "title");
                String persona = parseJsonValue(json, "persona");
                ChatSession session = new ChatSession(title == null ? "Loaded Chat" : title);
                session.persona = persona == null ? "Helpful Assistant" : persona;
                String messagesBlock = extractArrayBlock(json, "messages");
                if (messagesBlock != null) {
                    String[] entries = messagesBlock.split("\\},\\s*\\{");
                    for (String entry : entries) {
                        String cleaned = entry.replaceAll("^[\\s\\{]+|[\\}\\s]+$", "");
                        String role = parseJsonValue(cleaned, "role");
                        String content = parseJsonValue(cleaned, "content");
                        if (role != null && content != null) {
                            session.messages.add(new ChatMessage(role, content.replaceAll("\\\\n", "\n")));
                        }
                    }
                }
                return session;
            } catch (Exception e) {
                return null;
            }
        }

        private static String extractArrayBlock(String json, String key) {
            String needle = "\"" + key + "\"";
            int start = json.indexOf(needle);
            if (start < 0) {
                return null;
            }
            start = json.indexOf('[', start);
            int end = json.lastIndexOf(']');
            if (start < 0 || end < 0 || end <= start) {
                return null;
            }
            return json.substring(start + 1, end);
        }

        private static String parseJsonValue(String json, String key) {
            String needle = "\"" + key + "\": \"";
            int index = json.indexOf(needle);
            if (index < 0) {
                return null;
            }
            int start = index + needle.length();
            int end = json.indexOf('"', start);
            if (end < 0) {
                return null;
            }
            return json.substring(start, end).replaceAll("\\\\n", "\n").replaceAll("\\\\\"", "\"");
        }
    }

    private static class ChatMessage {
        final String role;
        final String content;

        ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    private static class RoundedPanel extends JPanel {
        RoundedPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), CORNER_RADIUS, CORNER_RADIUS);
            super.paintComponent(g2);
            g2.dispose();
        }
    }

    private static class RoundedBorder extends EmptyBorder {
        private final int radius;
        private final Color borderColor;

        RoundedBorder(int radius, Color borderColor) {
            super(radius, radius, radius, radius);
            this.radius = radius;
            this.borderColor = borderColor;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(borderColor);
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }
    }
}
