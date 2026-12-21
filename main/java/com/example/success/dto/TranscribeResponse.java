package com.example.success.dto;

/**
 * Response body for {@code POST /api/v1/transcribe}.
 *
 * @param text what the user said; empty when no speech was detected
 */
public record TranscribeResponse(String text) {
}
