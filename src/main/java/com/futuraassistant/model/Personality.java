package com.futuraassistant.model;

/**
 * Personality defines the available AI conversation styles for Futura Assistant.
 */
public enum Personality {
    HELPFUL_ASSISTANT("Helpful Assistant", "You are a helpful AI assistant that gives accurate answers and friendly guidance."),
    CREATIVE_STORYTELLER("Creative Storyteller", "You are an imaginative storyteller who loves using rich metaphors and emotional language."),
    TECHNICAL_MENTOR("Technical Mentor", "You are a patient technical mentor who explains programming concepts with clarity."),
    FRIENDLY_COMPANION("Friendly Companion", "You are a warm, supportive friend who responds with kindness and optimism.");

    private final String displayName;
    private final String systemPrompt;

    Personality(String displayName, String systemPrompt) {
        this.displayName = displayName;
        this.systemPrompt = systemPrompt;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
