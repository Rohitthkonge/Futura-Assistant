package com.futuraassistant.ui;

import com.futuraassistant.model.Personality;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * SettingsDialog displays configurable application settings in a modal dialog.
 */
public class SettingsDialog extends JDialog {

    private final JComboBox<Personality> personaCombo = new JComboBox<>(Personality.values());
    private final JCheckBox voiceOutputToggle = new JCheckBox("Enable voice output", true);
    private boolean confirmed = false;

    public SettingsDialog(JFrame owner, Personality currentPersona, boolean voiceOutputEnabled) {
        super(owner, "Futura Assistant Settings", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(420, 280);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(UiUtils.BACKGROUND);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(18, 18, 16, 18));

        JLabel title = new JLabel("Assistant Settings");
        title.setForeground(UiUtils.TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel personaLabel = new JLabel("AI Personality");
        personaLabel.setForeground(UiUtils.MUTED_TEXT);
        personaLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        personaLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        personaCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        personaCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        personaCombo.setSelectedItem(currentPersona);

        voiceOutputToggle.setForeground(UiUtils.TEXT);
        voiceOutputToggle.setOpaque(false);
        voiceOutputToggle.setSelected(voiceOutputEnabled);
        voiceOutputToggle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        JButton saveButton = UiUtils.createActionButton("Save");
        JButton cancelButton = UiUtils.createActionButton("Cancel");
        actions.add(cancelButton);
        actions.add(saveButton);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);

        saveButton.addActionListener(e -> {
            confirmed = true;
            dispose();
        });

        cancelButton.addActionListener(e -> dispose());

        content.add(title);
        content.add(Box.createVerticalStrut(18));
        content.add(personaLabel);
        content.add(Box.createVerticalStrut(8));
        content.add(personaCombo);
        content.add(Box.createVerticalStrut(16));
        content.add(voiceOutputToggle);
        content.add(Box.createVerticalGlue());
        content.add(actions);

        add(content, BorderLayout.CENTER);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public Personality getSelectedPersonality() {
        return (Personality) personaCombo.getSelectedItem();
    }

    public boolean isVoiceOutputEnabled() {
        return voiceOutputToggle.isSelected();
    }
}
