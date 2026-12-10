package com.example.success.llm;

import java.util.List;

/**
 * Provider-neutral LLM abstraction. The rest of the application depends only on this interface,
 * so the model or provider can change through configuration alone.
 */
public interface LlmClient {

    /**
     * Generates the assistant's next reply.
     *
     * @param messages ordered chat messages, system prompt first
     * @return the reply text, never blank
     * @throws LlmUnavailableException if the provider cannot be reached or returns no usable reply
     */
    String chat(List<LlmMessage> messages);
}
