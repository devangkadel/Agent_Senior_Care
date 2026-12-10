package com.example.success.memory;

import com.example.success.llm.LlmRole;

import java.time.Instant;

/** A stored turn of a conversation. */
public record ConversationMessage(LlmRole role, String content, Instant timestamp) {
}
