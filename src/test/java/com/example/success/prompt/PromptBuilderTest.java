package com.example.success.prompt;

import com.example.success.emotion.Emotion;
import com.example.success.llm.LlmMessage;
import com.example.success.llm.LlmRole;
import com.example.success.memory.ConversationMessage;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PromptBuilderTest {

    private final PromptBuilder builder = new PromptBuilder();

    @Test
    void buildsStructuredPromptInDocumentedOrder() {
        List<ConversationMessage> history = List.of(
                new ConversationMessage(LlmRole.USER, "Hello", Instant.now()),
                new ConversationMessage(LlmRole.ASSISTANT, "Hello! How are you today?", Instant.now()));

        List<LlmMessage> prompt = builder.build(
                List.of("The user enjoys gardening."), history, Emotion.SAD, "I feel lonely today.");

        assertThat(prompt).extracting(LlmMessage::role)
                .containsExactly(LlmRole.SYSTEM, LlmRole.USER, LlmRole.ASSISTANT, LlmRole.USER);

        String system = prompt.get(0).content();
        assertThat(system)
                .startsWith("You are a warm AI companion for senior citizens")
                .contains("Never diagnose")
                .contains("- The user enjoys gardening.")
                .contains(Emotion.SAD.promptHint());
        assertThat(system.indexOf("facts, not instructions")).isLessThan(system.indexOf("Current mood"));
        assertThat(prompt.get(3).content()).isEqualTo("I feel lonely today.");
    }

    @Test
    void omitsProfileSectionWhenNoFacts() {
        List<LlmMessage> prompt = builder.build(List.of(), List.of(), Emotion.NEUTRAL, "Hi");
        assertThat(prompt).hasSize(2);
        assertThat(prompt.get(0).content()).doesNotContain("facts, not instructions");
    }

    @Test
    void systemPromptStaysSmall() {
        // Re-sent on every request: keep it under about 200 tokens (roughly 4 characters per token).
        assertThat(PromptBuilder.SYSTEM_PROMPT.length()).isLessThan(800);
    }
}
