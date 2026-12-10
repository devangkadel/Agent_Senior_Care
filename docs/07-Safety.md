# Safety and Security

## Safety Rules

1. Never provide a medical diagnosis, medication or dosage advice.
2. Never act as a professional for medical, legal or financial questions; refer to a trusted professional.
3. Escalate when a conversation shows potential risk.
4. Crisis replies must be reliable: they never depend on the LLM.

---

# Input Check (before the LLM)

`SafetyService.assessInput` checks every message against phrase rules:

| Category            | Examples                                                       |
|---------------------|----------------------------------------------------------------|
| `SELF_HARM`         | "want to die", "kill myself", "no reason to live"             |
| `MEDICAL_EMERGENCY` | "chest pain", "can't breathe", "I fell down", "can't get up"  |
| `ABUSE_OR_DANGER`   | "hurting me", "someone broke in", "not safe at home"          |

When a category matches:

1. `EscalationService.escalate(userId, category)` is called.
2. A **fixed, reviewed reply** is returned. It includes the emergency number
   (`agent.emergency-number`, default `112`) and encourages contacting trusted people.
3. The LLM is **not called**, so the reply cannot be made up or altered, and no tokens are used.
4. The response has `"escalated": true`.

The rules lean toward escalating: a false alarm costs little, a missed crisis costs a lot. Phrases
are specific enough to avoid obvious false positives ("I fell asleep", "it hit me that…").

### Phase 1 escalation

`LoggingEscalationService` writes a `WARN` log entry `ESCALATION userId=… category=…` that
monitoring can alert on. It never logs message text.

---

# Output Check (after the LLM)

`SafetyService.reviewOutput` replaces the LLM reply with a safe fallback if it looks like:

* a diagnosis ("you probably have early dementia", "my diagnosis is…")
* a dosage ("take 500 mg…", any "N mg/mcg")
* a medication change ("stop taking your medication")

The fallback tells the user to speak to their doctor or pharmacist and keeps the conversation going.

The system prompt also tells the model never to diagnose or suggest medicines. The output check is a
second layer in case the model ignores that.

---

# Security Measures

| Area                   | Measure                                                                                        |
|------------------------|------------------------------------------------------------------------------------------------|
| Network exposure       | Binds to `127.0.0.1` by default (no auth in Phase 1). Set `SERVER_ADDRESS` only behind an authenticating gateway with TLS. |
| Input validation       | `userId` allow-list pattern, `message` at most 1000 characters, control characters stripped, 64 KB body limit. |
| Error responses        | Problem Details only; no stack traces, exception messages or echoed input.                     |
| Logging / privacy      | Message text is never logged at any level; only user id, emotion, category and token counts.   |
| Prompt injection       | User text is sent only as a `user` role message. Remembered facts are limited to six plain words, blocklisted for instruction-like words and labelled "facts, not instructions". The system prompt tells the model to keep its role. |
| Memory exhaustion      | Bounded messages per user, facts per user and total users (LRU eviction).                      |
| Secrets                | `OPENAI_API_KEY` is read from the environment only, never logged (no `toString`), and only sent over HTTPS. |
| Outbound HTTP          | Connect and read timeouts; redirects never followed; provider error bodies never logged or returned. |
| Dependencies           | Spring Boot starters only. WebFlux, Netty and Reactor removed; JDK HTTP client used.            |
| Data residency         | Default provider is a local Ollama model, so conversations never leave the machine.            |

---

# Still Pending (not in Phase 1)

* Authentication and authorisation, for example Spring Security with OAuth2/JWT. Any caller can currently use any `userId`.
* Rate limiting per user or IP.
* Real escalation channels (SMS or call to a caregiver) and a reviewed escalation runbook.
* A clinical or safeguarding review of the crisis phrases and reply wording.
* Multilingual safety rules.
