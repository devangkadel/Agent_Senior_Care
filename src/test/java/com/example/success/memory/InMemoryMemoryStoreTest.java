package com.example.success.memory;

import com.example.success.config.AgentProperties;
import com.example.success.llm.LlmRole;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryMemoryStoreTest {

    private static AgentProperties props(int maxMessages, int maxFacts, int maxUsers) {
        AgentProperties p = new AgentProperties();
        p.setMaxStoredMessagesPerUser(maxMessages);
        p.setMaxFactsPerUser(maxFacts);
        p.setMaxUsers(maxUsers);
        return p;
    }

    @Test
    void returnsRecentMessagesOldestFirst() {
        InMemoryMemoryStore store = new InMemoryMemoryStore(props(40, 5, 10));
        store.appendExchange("u1", "hi", "hello");
        store.appendExchange("u1", "how are you", "fine");

        List<ConversationMessage> recent = store.recentMessages("u1", 3);
        assertThat(recent).extracting(ConversationMessage::content).containsExactly("hello", "how are you", "fine");
        assertThat(recent.get(0).role()).isEqualTo(LlmRole.ASSISTANT);
        assertThat(store.recentMessages("unknown", 5)).isEmpty();
        assertThat(store.recentMessages("u1", 0)).isEmpty();
    }

    @Test
    void boundsMessagesPerUser() {
        InMemoryMemoryStore store = new InMemoryMemoryStore(props(4, 5, 10));
        for (int i = 0; i < 5; i++) {
            store.appendExchange("u1", "q" + i, "a" + i);
        }
        assertThat(store.recentMessages("u1", 100)).extracting(ConversationMessage::content)
                .containsExactly("q3", "a3", "q4", "a4");
    }

    @Test
    void boundsFactsAndKeepsNewest() {
        InMemoryMemoryStore store = new InMemoryMemoryStore(props(40, 2, 10));
        store.addFacts("u1", List.of("A", "B"));
        store.addFacts("u1", List.of("A"));   // refreshes A
        store.addFacts("u1", List.of("C"));   // evicts B, the oldest
        assertThat(store.facts("u1")).containsExactly("A", "C");
    }

    @Test
    void evictsLeastRecentlyActiveUser() {
        InMemoryMemoryStore store = new InMemoryMemoryStore(props(40, 5, 2));
        store.appendExchange("u1", "x", "y");
        store.appendExchange("u2", "x", "y");
        store.recentMessages("u1", 1);          // u1 used most recently
        store.appendExchange("u3", "x", "y");   // evicts u2
        assertThat(store.recentMessages("u2", 10)).isEmpty();
        assertThat(store.recentMessages("u1", 10)).hasSize(2);
        assertThat(store.recentMessages("u3", 10)).hasSize(2);
    }

    @Test
    void isSafeUnderConcurrentWrites() throws InterruptedException {
        InMemoryMemoryStore store = new InMemoryMemoryStore(props(200, 5, 10));
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 100; i++) {
            pool.submit(() -> store.appendExchange("u1", "q", "a"));
        }
        pool.shutdown();
        assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        assertThat(store.recentMessages("u1", 1000)).hasSize(200);
    }
}
