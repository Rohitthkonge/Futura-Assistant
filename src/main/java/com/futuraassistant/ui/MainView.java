package com.futuraassistant.ui;

import com.futuraassistant.model.ChatMessage;
import com.futuraassistant.model.Personality;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ListSelectionListener;

/**
 * MainView constructs the Swing interface for the Futura Assistant application.
 */
public class MainView extends JFrame {

    private final DefaultListModel<String> sessionListModel = new DefaultListModel<>();
    private final JList<String> sessionList = new JList<>(sessionListModel);
    private final JPanel messageFeed = new JPanel();
    private final JScrollPane feedScrollPane;
    private final JTextField inputField = UiUtils.createInputField();
    private final JButton sendButton = UiUtils.createActionButton("Send");
    private final JButton recordButton = UiUtils.createActionButton("Voice");
    private final JButton settingsButton = UiUtils.createActionButton("Settings");
    private final JButton exportButton = UiUtils.createActionButton("Export");
    private final JButton newSessionButton = UiUtils.createActionButton("New Chat");
    private final JComboBox<Personality> personaCombo = new JComboBox<>(Personality.values());
    private final JLabel statusLabel = new JLabel("Ready for Futura Assistant.");
    private final JLabel loadingSpinner = new JLabel(" ");
    private Timer spinnerTimer;
    private int spinnerFrame = 0;

    public MainView() {
        setTitle("Futura Assistant");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 760));
        setLocationRelativeTo(null);
        setBackground(UiUtils.BACKGROUND);
        setLayout(new BorderLayout());

        feedScrollPane = createMessageScrollPane();
        initUI();
        initPlaceholder();
        setIconImage(createAppIcon());
    }

    private void initPlaceholder() {
        inputField.setText("Ask Futura anything...");
        inputField.setForeground(UiUtils.MUTED_TEXT);
        inputField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (inputField.getText().equals("Ask Futura anything...")) {
                    inputField.setText("");
                    inputField.setForeground(UiUtils.TEXT);
                }
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (inputField.getText().isBlank()) {
                    inputField.setText("Ask Futura anything...");
                    inputField.setForeground(UiUtils.MUTED_TEXT);
                }
            }
        });
    }

    private void initUI() {
        JPanel contentPanel = new JPanel(new BorderLayout(14, 14));
        contentPanel.setBackground(UiUtils.BACKGROUND);
        contentPanel.setBorder(new EmptyBorder(18, 18, 18, 18));

        contentPanel.add(createSidebar(), BorderLayout.WEST);
        contentPanel.add(createChatPanel(), BorderLayout.CENTER);

        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel createSidebar() {
        JPanel sidebar = UiUtils.createCardPanel();
        sidebar.setPreferredSize(new Dimension(260, 0));
        sidebar.setLayout(new BorderLayout(16, 16));

        JLabel header = createSectionTitle("CHATS");
        sidebar.add(header, BorderLayout.NORTH);

        sessionList.setBackground(new Color(15, 18, 27));
        sessionList.setForeground(UiUtils.TEXT);
        sessionList.setSelectionBackground(UiUtils.ACCENT);
        sessionList.setSelectionForeground(Color.WHITE);
        sessionList.setFixedCellHeight(46);
        sessionList.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        sidebar.add(new JScrollPane(sessionList), BorderLayout.CENTER);

        JPanel sidebarControls = new JPanel(new GridLayout(3, 1, 10, 10));
        sidebarControls.setOpaque(false);
        sidebarControls.add(newSessionButton);
        sidebarControls.add(exportButton);
        sidebarControls.add(settingsButton);
        sidebar.add(sidebarControls, BorderLayout.SOUTH);

        return sidebar;
    }

    private JPanel createChatPanel() {
        JPanel chatPanel = UiUtils.createCardPanel();
        chatPanel.setLayout(new BorderLayout(14, 14));

        JPanel topBar = new JPanel(new BorderLayout(12, 12));
        topBar.setOpaque(false);
        topBar.add(createSectionTitle("Futura Assistant"), BorderLayout.WEST);

        personaCombo.setBackground(UiUtils.SURFACE_ALT);
        personaCombo.setForeground(UiUtils.TEXT);
        personaCombo.setBorder(new EmptyBorder(10, 10, 10, 10));
        topBar.add(personaCombo, BorderLayout.EAST);
        chatPanel.add(topBar, BorderLayout.NORTH);

        chatPanel.add(feedScrollPane, BorderLayout.CENTER);
        chatPanel.add(createInputArea(), BorderLayout.SOUTH);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(statusLabel, BorderLayout.WEST);
        footer.add(loadingSpinner, BorderLayout.EAST);
        chatPanel.add(footer, BorderLayout.PAGE_END);

        return chatPanel;
    }

    private JPanel createInputArea() {
        JPanel bottomBar = new JPanel(new BorderLayout(12, 12));
        bottomBar.setOpaque(false);

        bottomBar.add(inputField, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 10));
        actions.setOpaque(false);
        actions.add(sendButton);
        actions.add(recordButton);
        bottomBar.add(actions, BorderLayout.EAST);

        JPanel southContainer = new JPanel(new BorderLayout(10, 10));
        southContainer.setOpaque(false);
        southContainer.add(bottomBar, BorderLayout.CENTER);
        return southContainer;
    }

    private JScrollPane createMessageScrollPane() {
        messageFeed.setLayout(new BoxLayout(messageFeed, BoxLayout.Y_AXIS));
        messageFeed.setBackground(UiUtils.SURFACE);
        messageFeed.setOpaque(true);

        JScrollPane scrollPane = new JScrollPane(messageFeed);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setViewportBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(14);
        return scrollPane;
    }

    private JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UiUtils.TEXT);
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 20));
        return label;
    }

    private Image createAppIcon() {
        Image image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        return image;
    }

    public void bindSessionSelection(ListSelectionListener listener) {
        sessionList.addListSelectionListener(listener);
    }

    public void bindNewSessionAction(java.awt.event.ActionListener listener) {
        newSessionButton.addActionListener(listener);
    }

    public void bindSendAction(java.awt.event.ActionListener listener) {
        sendButton.addActionListener(listener);
    }

    public void bindRecordAction(java.awt.event.ActionListener listener) {
        recordButton.addActionListener(listener);
    }

    public void bindSettingsAction(java.awt.event.ActionListener listener) {
        settingsButton.addActionListener(listener);
    }

    public void bindExportAction(java.awt.event.ActionListener listener) {
        exportButton.addActionListener(listener);
    }

    public void bindInputEnter(java.awt.event.KeyAdapter adapter) {
        inputField.addKeyListener(adapter);
    }

    public void updateSessionList(List<String> sessions, int selectedIndex) {
        sessionListModel.clear();
        sessions.forEach(sessionListModel::addElement);
        if (!sessions.isEmpty()) {
            sessionList.setSelectedIndex(Math.min(selectedIndex, sessions.size() - 1));
        }
    }

    public void renderMessages(List<ChatMessage> messages) {
        messageFeed.removeAll();
        messages.forEach(this::appendMessageBubble);
        messageFeed.revalidate();
        messageFeed.repaint();
        autoScrollToBottom();
    }

    private void autoScrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = feedScrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    public void appendMessageBubble(ChatMessage message) {
        JPanel bubble = UiUtils.createBubblePanel(message.getRole().equals("User") ? UiUtils.USER_BUBBLE : UiUtils.AI_BUBBLE);
        JTextArea content = new JTextArea(message.getContent());
        content.setWrapStyleWord(true);
        content.setLineWrap(true);
        content.setEditable(false);
        content.setOpaque(false);
        content.setForeground(UiUtils.TEXT);
        content.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        content.setBorder(null);

        JLabel roleLabel = new JLabel(message.getRole());
        roleLabel.setForeground(UiUtils.MUTED_TEXT);
        roleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));

        bubble.add(roleLabel, BorderLayout.NORTH);
        bubble.add(content, BorderLayout.CENTER);

        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel avatar = UiUtils.createAvatar(message.getRole().startsWith("A") ? "AI" : "U",
                message.getRole().equals("User") ? UiUtils.ACCENT : new Color(44, 160, 255));

        if (message.getRole().equals("User")) {
            row.add(bubble, BorderLayout.EAST);
            row.add(avatar, BorderLayout.WEST);
        } else {
            row.add(avatar, BorderLayout.WEST);
            row.add(bubble, BorderLayout.CENTER);
        }
        row.setBorder(new EmptyBorder(8, 0, 8, 0));
        messageFeed.add(row);
    }

    public void clearInput() {
        inputField.setText("");
    }

    public String getUserInput() {
        String text = inputField.getText().trim();
        return text.equals("Ask Futura anything...") ? "" : text;
    }

    public void setStatus(String status) {
        statusLabel.setText(status);
    }

    public void setLoading(boolean loading) {
        if (spinnerTimer != null && spinnerTimer.isRunning()) {
            spinnerTimer.stop();
        }
        if (loading) {
            loadingSpinner.setText("Loading");
            spinnerFrame = 0;
            spinnerTimer = new Timer(250, e -> loadingSpinner.setText("Loading" + ".".repeat((spinnerFrame++ % 3) + 1)));
            spinnerTimer.start();
        } else {
            loadingSpinner.setText(" ");
        }
    }

    public Personality getSelectedPersonality() {
        return (Personality) personaCombo.getSelectedItem();
    }

    public void setSelectedPersonality(Personality personality) {
        personaCombo.setSelectedItem(personality);
    }

    public int getSelectedSessionIndex() {
        return sessionList.getSelectedIndex();
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Futura Error", JOptionPane.ERROR_MESSAGE);
    }

    public Path showExportDialog() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export chat session");
        chooser.setSelectedFile(Path.of("futura-chat-export.json").toFile());
        int result = chooser.showSaveDialog(this);
        return result == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile().toPath() : null;
    }
}
