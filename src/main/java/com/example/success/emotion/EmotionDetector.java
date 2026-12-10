package com.example.success.emotion;

/** Detects the dominant emotion of a user message. */
public interface EmotionDetector {

    Emotion detect(String message);
}
