package com.example.success.speech;

/** The uploaded audio is missing, too large or in the wrong format. Mapped to HTTP 400. The message is safe to show. */
public class InvalidAudioException extends RuntimeException {

    public InvalidAudioException(String message) {
        super(message);
    }
}
