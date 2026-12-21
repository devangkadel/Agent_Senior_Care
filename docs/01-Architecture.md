# Senior Care Agent

## Objective

Build an Agentic AI application that assists senior citizens who live alone.

The assistant should:

- Have empathetic conversations
- Detect emotions
- Remember previous conversations
- Encourage healthy social interaction
- Never provide medical diagnosis
- Escalate when conversations indicate potential risk

## Technology

- Java 17
- Spring Boot
- Maven
- Ollama
- Local LLM
- REST APIs
- Voice input: speech to text with whisper.cpp (open source, local), see 11-Voice.md
- Single-page web UI (vanilla HTML, CSS and JS) served from `static/`, see 10-UI.md

## Layers

```
Browser (static/index.html)  ──HTTP JSON──►  ChatController ─► AgentService ─► LlmClient (Ollama / OpenAI)
  chat history in localStorage                                   ├─ Emotion, Safety, Memory, Prompt
```

Voice: Browser ─► `SpeechController` ─► `SpeechService` ─► `WhisperCppClient` ─► local whisper.cpp server.

The UI is same-origin with the API. It owns chat history (browser); the backend owns conversation memory per `userId`.
