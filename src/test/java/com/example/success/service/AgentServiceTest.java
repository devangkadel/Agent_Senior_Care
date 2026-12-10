package com.example.success.service;

import com.example.success.config.AgentProperties;
import com.example.success.dto.ChatResponse;
import com.example.success.emotion.Emotion;
import com.example.success.emotion.KeywordEmotionDetector;
import com.example.success.llm.LlmClient;
import com.example.success.llm.LlmMessage;
import com.example.success.llm.LlmRole;
import com.example.success.llm.LlmUnavailableException;
import com.example.success.memory.FactExtractor;
import com.example.success.memory.InMemoryMemoryStore;
import com.example.success.prompt.PromptBuilder;
import com.example.success.safety.EscalationService;
import com.example.success.safety.RiskCategory;
import com.example.success.safety.SafetyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentServiceTest {

    /** Records prompts and returns a scripted reply. */
    static final class FakeLlm implements LlmClient {
        final List<List<LlmMessage>> prompts = new ArrayList<>();
        Function<List<LlmMessage>, String> reply = p -> "That sounds lovely. Tell me more?";

        @Override
        public String chat(List<LlmMessage> messages) {
            prompts.add(messages);
            return reply.apply(messages);
        }
    }

    static final class RecordingEscalation implements EscalationService {
        final List<RiskCategory> events = new ArrayList<>();

        @Override
        public void escalate(String userId, RiskCategory category) {
            events.add(category);
        }
    }

    private FakeLlm llm;
    private RecordingEscalation escalation;
    private InMemoryMemoryStore memory;
    private AgentService agent;

    @BeforeEach
    void setUp() {
        AgentProperties props = new AgentProperties();
        props.setHistoryWindow(4);
        llm = new FakeLlm();
        escalation = new RecordingEscalation();
        memory = new InMemoryMemoryStore(props);
        agent = new AgentService(new KeywordEmotionDetector(), new SafetyService(props), escalation,
                memory, new FactExtractor(), new PromptBuilder(), llm, props);
    }

    @Test
    void normalConversationCallsLlmAndStoresMemory() {
        ChatResponse response = agent.chat("u1", "I feel lonely today");

        assertThat(response.response()).isEqualTo("That sounds lovely. Tell me more?");
        assertThat(response.emotion()).isEqualTo(Emotion.LONELY);
        assertThat(response.escalated()).isFalse();
        assertThat(llm.prompts).hasSize(1);
        assertThat(llm.prompts.get(0).get(0).content()).contains(Emotion.LONELY.promptHint());
        assertThat(memory.recentMessages("u1", 10)).hasSize(2);
        assertThat(escalation.events).isEmpty();
    }

    @Test
    void laterTurnsIncludeHistoryAndRememberedFacts() {
        agent.chat("u1", "I really enjoy gardening.");
        agent.chat("u1", "Good morning");
        agent.chat("u1", "What should I do today?");

        List<LlmMessage> lastPrompt = llm.prompts.get(2);
        assertThat(lastPrompt.get(0).content()).contains("The user enjoys gardening.");
        // system + 4 history messages (window) + current message
        assertThat(lastPrompt).hasSize(6);
        assertThat(lastPrompt.get(lastPrompt.size() - 1)).isEqualTo(LlmMessage.user("What should I do today?"));
        assertThat(lastPrompt.get(1).role()).isEqualTo(LlmRole.USER);
    }

    @Test
    void crisisIsEscalatedWithoutCallingLlm() {
        ChatResponse response = agent.chat("u1", "I fell over and I can't get up");

        assertThat(response.escalated()).isTrue();
        assertThat(response.response()).contains("112");
        assertThat(llm.prompts).isEmpty();
        assertThat(escalation.events).containsExactly(RiskCategory.MEDICAL_EMERGENCY);
    }

    @Test
    void unsafeLlmOutputIsReplaced() {
        llm.reply = p -> "You probably have early dementia. Take 5 mg of donepezil.";

        ChatResponse response = agent.chat("u1", "I keep forgetting things");

        assertThat(response.response()).startsWith("I'm not able to give medical advice");
        assertThat(memory.recentMessages("u1", 1).get(0).content()).startsWith("I'm not able to give medical advice");
    }

    @Test
    void llmFailurePropagatesAndStoresNothing() {
        llm.reply = p -> {
            throw new LlmUnavailableException("down");
        };

        assertThatThrownBy(() -> agent.chat("u1", "Hello")).isInstanceOf(LlmUnavailableException.class);
        assertThat(memory.recentMessages("u1", 10)).isEmpty();
    }

    @Test
    void controlCharactersAreStrippedAndEmptyResultRejected() {
        assertThat(AgentService.sanitize("  hi\u0000 there\u001b \n ")).isEqualTo("hi there");
        assertThatThrownBy(() -> agent.chat("u1", "\u0000\u0007"))
                .isInstanceOf(InvalidMessageException.class);
    }
}
