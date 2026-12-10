package com.example.success.dto;

import com.example.success.emotion.Emotion;

/**
 * Response body for {@code POST /api/v1/chat}.
 *
 * @param response  the assistant's reply
 * @param emotion   emotion detected in the user's message
 * @param escalated true when the message showed risk and was escalated; the reply is then a fixed safety message
 */
public record ChatResponse(String response, Emotion emotion, boolean escalated) {
}
