# LLM Abstraction

## Purpose

The agent depends only on the `LlmClient` interface, so the provider or model can change through
configuration alone:

```java
public interface LlmClient {
    String chat(List<LlmMessage> messages);   // system prompt first, then history, then the user message
}
```

A chat-style message list is used rather than a single prompt string. Both Ollama and OpenAI accept it
natively, and it keeps user text in the `user` role, apart from the system instructions.

---

# Providers

| `llm.provider` | Class          | Endpoint                         | Notes                                    |
|----------------|----------------|----------------------------------|------------------------------------------|
| `ollama` (default) | `OllamaClient` | `POST {base-url}/api/chat`       | Local; no data leaves the machine; free. |
| `openai`       | `OpenAiClient` | `POST {base-url}/chat/completions` | Needs `OPENAI_API_KEY`; HTTPS only; app won't start without a key. |

Exactly one client bean is created, chosen with `@ConditionalOnProperty`.

---

# Model Choice (Phase 1)

**Default: `llama3.2:3b` on Ollama.**

* About 2 GB download; runs on a normal laptop CPU with no GPU needed.
* Good at following instructions and at a warm conversational tone for its size.
* No per-token cost, and conversations stay on the device, which suits sensitive data about seniors.

Alternatives, changed through `OLLAMA_MODEL`:

| Model          | When to use                                         |
|----------------|-----------------------------------------------------|
| `llama3.2:1b`  | Very low-spec hardware; noticeably weaker replies.  |
| `qwen2.5:3b`   | Similar size; also good at following instructions.  |
| `llama3.1:8b`  | Better replies once more RAM or a GPU is available. |

Hosted fallback: `gpt-4.1-mini` (low price per token). Use `OPENAI_MODEL=gpt-4.1-nano` for the
lowest cost.

---

# Token Minimisation

| Lever                       | Setting / mechanism                                | Effect                                  |
|-----------------------------|----------------------------------------------------|-----------------------------------------|
| Short system prompt         | Under 800 characters (enforced by a unit test)     | About 170 fixed tokens per request      |
| History window              | `agent.history-window: 6` (3 exchanges)            | Prompt doesn't grow with the conversation |
| Reply cap                   | `llm.max-response-tokens: 256` + "2 to 4 short sentences" | Short, cheap replies             |
| Message cap                 | 1000 characters per user message                   | At most about 250 tokens of user input  |
| Rule-based emotion / safety | No extra LLM calls                                 | One LLM call per message, at most       |
| Crisis path                 | LLM skipped                                        | 0 tokens                                |
| Small context               | `num_ctx: 4096` on Ollama                          | Less RAM, faster prompt processing      |

Token counts per request are logged at DEBUG level (`APP_LOG_LEVEL=DEBUG`).

---

# Resilience

* Connect timeout 5 s, read timeout 60 s (configurable).
* Any failure becomes `LlmUnavailableException`, which returns **503** with a friendly message. The
  exchange is not stored in memory.
* Redirects are never followed; provider error bodies are never logged (they can echo the prompt).
