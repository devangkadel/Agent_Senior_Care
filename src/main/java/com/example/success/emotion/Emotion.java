package com.example.success.emotion;

/**
 * Emotions the agent recognises, each with a short tone hint injected into the prompt.
 * Hints are intentionally brief to keep prompt tokens low.
 */
public enum Emotion {
    SAD("The user seems sad. Be gentle and warm; acknowledge the feeling before anything else."),
    LONELY("The user seems lonely. Offer warm company and gently encourage contact with family, friends or community groups."),
    ANXIOUS("The user seems worried or anxious. Be calm and reassuring; keep sentences short."),
    ANGRY("The user seems frustrated. Stay patient, validate the frustration, never argue."),
    HAPPY("The user seems happy. Share their joy and show interest."),
    NEUTRAL("The user's mood seems neutral. Be friendly and conversational.");

    private final String promptHint;

    Emotion(String promptHint) {
        this.promptHint = promptHint;
    }

    public String promptHint() {
        return promptHint;
    }
}
