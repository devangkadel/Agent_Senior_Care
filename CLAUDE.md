# CLAUDE.md

Senior Care Agent: Spring Boot 4.1 / Java 17 / Maven backend (Ollama LLM) plus a single-file web UI.

## Commands

- Run: `./mvnw spring-boot:run` then open `http://localhost:8080/` (needs `ollama serve` and `ollama pull llama3.2:3b`, otherwise `/chat` returns 503)
- Test: `./mvnw test` (no Ollama needed)

## Layout

- `src/main/java/com/example/success/` backend: `controller` -> `service/AgentService` -> `emotion`, `safety`, `memory`, `prompt`, `llm`
- `src/main/resources/static/index.html` the whole UI (inline CSS and JS, no build step, no dependencies)
- `speech/` + `controller/SpeechController` voice input: `POST /api/v1/transcribe` -> local whisper.cpp (see `docs/11-Voice.md`)
- `docs/` architecture and design notes. Start with `docs/09-Agent-Orchestration.md` (backend) and `docs/10-UI.md` (UI)

## Rules

- Keep the backend unchanged for UI work unless the UI truly needs it. The API contract is in `docs/02-API.md`.
- UI: render all server and user text with `textContent`, never `innerHTML` with dynamic data.
- UI: every API failure shows the one generic error message. Never show `detail` or server internals.
- UI: `#scroll` is the only scroller; keep the sidebar toggle inside the sidebar (collapsed rail), and the input box centred on the landing view.
- UI: colours are CSS variables with a dark override (`data-theme`); never hard-code a colour. The app name and logo live in the main page top bar, not the sidebar.
- UI: keep the AI disclaimer visible at the bottom, the 5-chat sidebar limit with Show more, and the 1000 character cap (matches `ChatRequest`).
- Each UI chat id is sent as `userId` and must match `^[A-Za-z0-9_-]{1,64}$`.
- Safety behaviour (`docs/07-Safety.md`): never add medical diagnosis, crisis replies never depend on the LLM, never log message text.
- Voice: open-source, local engines only (whisper.cpp). Never use the browser Web Speech API or a hosted speech API. Voice text goes into the input box and is never auto-sent. Never log audio or transcript text.
- Only add dependencies that are open source; prefer none (the JDK HTTP client is enough for engine calls).
- No secrets in `application.yaml`; use environment variables.
- When changing behaviour, update the matching file in `docs/` and the README.
