package com.example.success.memory;

import com.example.success.config.AgentProperties;
import com.example.success.llm.LlmRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Thread-safe, bounded, in-memory {@link MemoryStore} (Phase 1: no database).
 *
 * <p>Bounded in every dimension: messages per user, facts per user and number of users (least
 * recently active user evicted first). Data is lost on restart, which is acceptable for Phase 1
 * and also means no personal data is persisted to disk.</p>
 */
@Component
public class InMemoryMemoryStore implements MemoryStore {

    private final int maxMessagesPerUser;
    private final int maxFactsPerUser;
    private final Clock clock;
    private final Map<String, UserMemory> users;

    @Autowired
    public InMemoryMemoryStore(AgentProperties properties) {
        this(properties, Clock.systemUTC());
    }

    InMemoryMemoryStore(AgentProperties properties, Clock clock) {
        this.maxMessagesPerUser = properties.getMaxStoredMessagesPerUser();
        this.maxFactsPerUser = properties.getMaxFactsPerUser();
        this.clock = clock;
        int maxUsers = properties.getMaxUsers();
        // Access-ordered LinkedHashMap gives LRU eviction; guarded by synchronized(users).
        this.users = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, UserMemory> eldest) {
                return size() > maxUsers;
            }
        };
    }

    @Override
    public List<ConversationMessage> recentMessages(String userId, int limit) {
        UserMemory memory = existing(userId);
        if (memory == null || limit <= 0) {
            return List.of();
        }
        synchronized (memory) {
            List<ConversationMessage> all = new ArrayList<>(memory.messages);
            return List.copyOf(all.subList(Math.max(0, all.size() - limit), all.size()));
        }
    }

    @Override
    public void appendExchange(String userId, String userMessage, String assistantReply) {
        UserMemory memory = getOrCreate(userId);
        Instant now = clock.instant();
        synchronized (memory) {
            memory.messages.addLast(new ConversationMessage(LlmRole.USER, userMessage, now));
            memory.messages.addLast(new ConversationMessage(LlmRole.ASSISTANT, assistantReply, now));
            while (memory.messages.size() > maxMessagesPerUser) {
                memory.messages.removeFirst();
            }
        }
    }

    @Override
    public List<String> facts(String userId) {
        UserMemory memory = existing(userId);
        if (memory == null) {
            return List.of();
        }
        synchronized (memory) {
            return List.copyOf(memory.facts);
        }
    }

    @Override
    public void addFacts(String userId, Collection<String> facts) {
        if (facts.isEmpty() || maxFactsPerUser == 0) {
            return;
        }
        UserMemory memory = getOrCreate(userId);
        synchronized (memory) {
            for (String fact : facts) {
                // Re-adding moves a fact to the newest position so it survives eviction.
                memory.facts.remove(fact);
                memory.facts.add(fact);
            }
            while (memory.facts.size() > maxFactsPerUser) {
                memory.facts.remove(memory.facts.iterator().next());
            }
        }
    }

    private UserMemory existing(String userId) {
        synchronized (users) {
            return users.get(userId);
        }
    }

    private UserMemory getOrCreate(String userId) {
        synchronized (users) {
            return users.computeIfAbsent(userId, id -> new UserMemory());
        }
    }

    private static final class UserMemory {
        private final Deque<ConversationMessage> messages = new ArrayDeque<>();
        private final LinkedHashSet<String> facts = new LinkedHashSet<>();
    }
}
