package com.example.success.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request body for {@code POST /api/v1/chat}.
 *
 * @param userId  opaque id of the senior user; restricted characters keep it safe to log and use as a key
 * @param message what the user said; length-capped to bound memory use and prompt tokens
 */
public record ChatRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Za-z0-9_-]{1,64}$",
                message = "must be 1-64 characters: letters, digits, '_' or '-'")
        String userId,

        @NotBlank
        @Size(max = 1000)
        String message) {
}
