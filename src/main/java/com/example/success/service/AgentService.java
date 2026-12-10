package com.example.success.service;

import com.example.success.config.AgentProperties;
import com.example.success.dto.ChatResponse;
import com.example.success.emotion.Emotion;
import com.example.success.emotion.EmotionDetector;
import com.example.success.llm.LlmClient;
import com.example.success.llm.LlmMessage;
import com.example.success.memory.FactExtractor;
import com.example.success.memory.MemoryStore;
import com.example.success.prompt.PromptBuilder;
import com.example.success.safety.EscalationService;
import com.example.success.safety.RiskCategory;
import com.example.success.safety.SafetyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Runs the agent workflow from docs/03-Agent.md:
 * <pre>
 * User → Emotion Detection → (risk check) → Memory Retrieval → Prompt Builder → LLM → Safety Check → Response
 * </pre>
 * The risk check runs before the LLM: a crisis gets a fixed reply and an escalation right away,
 * without waiting on or depending on the model.
 *
 * <p>Logging records only metadata (user id, emotion, sizes). Message text is never logged.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final EmotionDetector emotionDetector;
    private final SafetyService safetyService;
    private final EscalationService escalationService;
    private final MemoryStore memoryStore;
    private final FactExtractor factExtractor;
    private final PromptBuilder promptBuilder;
    private final LlmClient llmClient;
    private final AgentProperties properties;

    public ChatResponse chat(String userId, String rawMessage) {
        String message = sanitize(rawMessage);
        if (message.isEmpty()) {
            throw new InvalidMessageException("message must contain readable text");
        }

        // 1. Emotion detection
        Emotion emotion = emotionDetector.detect(message);

        // 2. Risk check on input: escalate and reply with fixed text, without calling the LLM
        RiskCategory risk = safetyService.assessInput(message);
        if (risk.requiresEscalation()) {
            escalationService.escalate(userId, risk);
            String reply = safetyService.crisisResponse(risk);
            memoryStore.appendExchange(userId, message, reply);
            return new ChatResponse(reply, emotion, true);
        }

        // 3. Memory retrieval
        List<String> facts = memoryStore.facts(userId);
        var history = memoryStore.recentMessages(userId, properties.getHistoryWindow());

        // 4. Prompt builder
        List<LlmMessage> prompt = promptBuilder.build(facts, history, emotion, message);

        // 5. LLM (throws LlmUnavailableException, mapped to 503 by the exception handler)
        String llmReply = llmClient.chat(prompt);

        // 6. Safety check on output
        String reply = safetyService.reviewOutput(llmReply);
        if (!reply.equals(llmReply)) {
            log.info("Unsafe LLM output replaced with fallback userId={}", userId);
        }

        // 7. Save short-term and long-term memory
        memoryStore.appendExchange(userId, message, reply);
        memoryStore.addFacts(userId, factExtractor.extract(message));

        log.debug("Chat handled userId={} emotion={} historyTurns={} facts={}",
                userId, emotion, history.size(), facts.size());
        return new ChatResponse(reply, emotion, false);
    }

    /** Strips control characters (keeping newlines and tabs) and surrounding whitespace. */
    static String sanitize(String message) {
        return message.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "").strip();
    }
}
