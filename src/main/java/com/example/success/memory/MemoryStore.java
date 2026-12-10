package com.example.success.memory;

import java.util.Collection;
import java.util.List;

/**
 * Conversation memory (see docs/05-Memory.md). Phase 1 is in-memory; a database-backed
 * implementation can replace it without touching the agent.
 */
public interface MemoryStore {

    /** Short-term memory: the most recent messages, oldest first. */
    List<ConversationMessage> recentMessages(String userId, int limit);

    /** Stores one user message and the assistant's reply as a single step. */
    void appendExchange(String userId, String userMessage, String assistantReply);

    /** Long-term memory: meaningful facts the user has shared, oldest first. */
    List<String> facts(String userId);

    void addFacts(String userId, Collection<String> facts);
}
