package com.example.success.llm;

/** Chat roles shared by Ollama and OpenAI-compatible chat APIs. */
public enum LlmRole {
    SYSTEM("system"),
    USER("user"),
    ASSISTANT("assistant");

    private final String apiValue;

    LlmRole(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
