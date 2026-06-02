package com.futuraassistant.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * UiUtils provides reusable styling helpers for the Futura Assistant Swing UI.
 */
public final class UiUtils {

    public static final Color BACKGROUND = new Color(10, 12, 18);
    public static final Color SURFACE = new Color(22, 24, 34);
    public static final Color SURFACE_ALT = new Color(28, 31, 45);
    public static final Color ACCENT = new Color(77, 124, 255);
    public static final Color TEXT = new Color(235, 238, 245);
    public static final Color MUTED_TEXT = new Color(155, 165, 185);
    public static final Color USER_BUBBLE = new Color(35, 90, 175);
    public static final Color AI_BUBBLE = new Color(44, 50, 68);
    public static final int CORNER_RADIUS = 20;

    private UiUtils() {
        // Utility class. Prevent instantiation.
    }

    public static JButton createActionButton(String label) {
        JButton button = new JButton(label);
        button.setForeground(Color.WHITE);
        button.setBackground(ACCENT);
        button.setFocusPainted(false);
        button.setBorder(new RoundedBorder(CORNER_RADIUS, new Color(0, 0, 0, 0)));
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addHoverEffect(button, ACCENT.darker(), ACCENT.brighter());
        return button;
    }

    public static JTextField createInputField() {
        JTextField field = new JTextField();
        field.setBackground(new Color(22, 25, 37));
        field.setForeground(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(18, new Color(80, 106, 255)),
                new EmptyBorder(12, 14, 12, 14)));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        field.setCaretColor(TEXT);
        return field;
    }

    public static JPanel createCardPanel() {
        JPanel panel = new RoundedPanel(20, SURFACE);
        panel.setLayout(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(14, 14, 14, 14));
        return panel;
    }

    public static JPanel createBubblePanel(Color background) {
        JPanel bubble = new RoundedPanel(18, background);
        bubble.setLayout(new BorderLayout());
        bubble.setOpaque(false);
        bubble.setBorder(new EmptyBorder(10, 12, 10, 12));
        return bubble;
    }

    public static JLabel createAvatar(String initials, Color background) {
        JLabel avatar = new JLabel(initials, SwingConstants.CENTER);
        avatar.setOpaque(true);
        avatar.setBackground(background);
        avatar.setForeground(Color.WHITE);
        avatar.setPreferredSize(new Dimension(40, 40));
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        avatar.setBorder(new EmptyBorder(6, 6, 6, 6));
        return avatar;
    }

    public static void addHoverEffect(JButton button, Color enter, Color exit) {
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(enter);
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(exit);
            }
        });
    }

    private static class RoundedBorder extends javax.swing.border.AbstractBorder {
        private final int radius;
        private final Color color;

        RoundedBorder(int radius, Color color) {
            this.radius = radius;
            this.color = color;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color color;

        RoundedPanel(int radius, Color color) {
            this.radius = radius;
            this.color = color;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            super.paintComponent(g2);
            g2.dispose();
        }
    }
}
