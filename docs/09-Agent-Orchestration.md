# Agent Orchestration

## Purpose

`AgentService` runs the workflow from 03-Agent.md for each `POST /api/v1/chat`.

---

# Flow

```
Request (validated: userId pattern, message at most 1000 chars)
  │
  ▼
Clean input (strip control characters; reject if empty)          → 400
  │
  ▼
1. Emotion detection            KeywordEmotionDetector
  │
  ▼
2. Risk check (input)           SafetyService.assessInput
  ├── risk found ──► EscalationService.escalate
  │                  fixed crisis reply, stored in memory
  │                  return { escalated: true }          (LLM not called)
  ▼
3. Memory retrieval             facts + last N messages (MemoryStore)
  │
  ▼
4. Prompt builder               PromptBuilder (docs/04-Prompts.md structure)
  │
  ▼
5. LLM                          LlmClient (Ollama by default)       → 503 on failure
  │
  ▼
6. Safety check (output)        SafetyService.reviewOutput
  │
  ▼
7. Save memory                  append exchange; extract facts (FactExtractor)
  │
  ▼
Response { response, emotion, escalated: false }
```

Why the risk check comes before the LLM: a crisis reply has to be fast, reliable and wording that
has been reviewed. It must not depend on the model being up or behaving well.

---

# Components

| Step | Interface / class                            | Phase 1 implementation         | Swap later for                           |
|------|----------------------------------------------|--------------------------------|------------------------------------------|
| 1    | `EmotionDetector`                            | `KeywordEmotionDetector`       | LLM / classifier-based detector          |
| 2, 6 | `SafetyService`                              | Phrase rules                   | Moderation model + rules                 |
| 2    | `EscalationService`                          | `LoggingEscalationService`     | Caregiver SMS/call, on-call queue        |
| 3, 7 | `MemoryStore`                                | `InMemoryMemoryStore`          | H2 / PostgreSQL / vector store           |
| 7    | `FactExtractor`                              | Regex rules                    | LLM summarisation                        |
| 4    | `PromptBuilder`                              | Single system message + turns  | Adds RAG, reminders, tool results        |
| 5    | `LlmClient`                                  | `OllamaClient` / `OpenAiClient`| Any provider                             |

Every step depends only on an interface, so each can be replaced without changing the orchestration.

---

# Failure Behaviour

| Failure                     | Result                                                       |
|-----------------------------|--------------------------------------------------------------|
| Invalid input               | 400 Problem Details; nothing stored                          |
| LLM down / timeout / empty  | 503 with friendly message; nothing stored                    |
| Unsafe LLM output           | Fallback reply returned and stored                           |
| Crisis detected             | Escalated; fixed reply; still works when the LLM is down     |
