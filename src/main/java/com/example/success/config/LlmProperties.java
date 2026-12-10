package com.example.success.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * LLM settings bound from {@code llm.*}. Validated at startup so a misconfiguration fails fast
 * instead of surfacing as a runtime error during a conversation.
 *
 * <p>Deliberately no Lombok {@code @Data}/{@code @ToString}: this object holds an API key and
 * must never be rendered into logs.</p>
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    public enum Provider { OLLAMA, OPENAI }

    @NotNull
    private Provider provider = Provider.OLLAMA;

    /** Hard cap on generated tokens per reply; the main lever for token usage. */
    @Min(32)
    @Max(1024)
    private int maxResponseTokens = 256;

    /** Low temperature keeps replies calm and predictable. */
    @DecimalMin("0.0")
    @DecimalMax("1.5")
    private double temperature = 0.6;

    @NotNull
    private Duration connectTimeout = Duration.ofSeconds(5);

    @NotNull
    private Duration readTimeout = Duration.ofSeconds(60);

    @Valid
    private Ollama ollama = new Ollama();

    @Valid
    private OpenAi openai = new OpenAi();

    @Getter
    @Setter
    public static class Ollama {
        @NotBlank
        private String baseUrl = "http://localhost:11434";
        @NotBlank
        private String model = "llama3.2:3b";
        /** Context window requested from Ollama; small values save memory and prompt-processing time. */
        @Min(512)
        @Max(32768)
        private int contextWindow = 4096;
        /** How long Ollama keeps the model loaded between requests. */
        @NotBlank
        private String keepAlive = "10m";
    }

    @Getter
    @Setter
    public static class OpenAi {
        @NotBlank
        private String baseUrl = "https://api.openai.com/v1";
        @NotBlank
        private String model = "gpt-4.1-mini";
        /** Supplied only through the OPENAI_API_KEY environment variable; never committed. */
        private String apiKey;
    }
}
