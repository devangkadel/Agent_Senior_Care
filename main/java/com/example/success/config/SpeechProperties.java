package com.example.success.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Speech-to-text settings bound from {@code speech.*}. */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "speech")
public class SpeechProperties {

    /** Base URL of a local whisper.cpp server ({@code whisper-server}). */
    @NotBlank
    private String baseUrl = "http://localhost:8081";

    @NotNull
    private Duration connectTimeout = Duration.ofSeconds(5);

    @NotNull
    private Duration readTimeout = Duration.ofSeconds(60);

    /** Upload cap. 16 kHz mono 16-bit WAV is about 32 KB per second, so 4 MB is roughly two minutes. */
    @Min(32_000)
    @Max(20_000_000)
    private int maxAudioBytes = 4_000_000;

    /** Language code such as {@code en}, or {@code auto} with a multilingual model. */
    @NotBlank
    private String language = "en";
}
