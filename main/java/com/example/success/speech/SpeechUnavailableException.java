package com.example.success.speech;

/** The speech engine could not be reached or failed. Mapped to HTTP 503. */
public class SpeechUnavailableException extends RuntimeException {

    public SpeechUnavailableException(String message) {
        super(message);
    }

    public SpeechUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
