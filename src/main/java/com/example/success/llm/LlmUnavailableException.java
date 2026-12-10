package com.example.success.llm;

/**
 * Raised when the LLM cannot produce a reply. The message is for logs only and is never returned
 * to API callers, so provider details and URLs do not leak.
 */
public class LlmUnavailableException extends RuntimeException {

    public LlmUnavailableException(String message) {
        super(message);
    }

    public LlmUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
