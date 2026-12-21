# Senior Care Agent

An empathetic AI companion for senior citizens who live alone. It detects emotion, remembers
past conversations, never gives medical diagnoses, and escalates when a conversation shows risk.

Java 17 · Spring Boot 4.1 · Maven · Ollama (local LLM) · Vanilla HTML/CSS/JS web UI · whisper.cpp (local speech to text)

## Quick start

```bash
# 1. Install Ollama (https://ollama.com) and pull the default model (about 2 GB)
ollama pull llama3.2:3b
ollama serve            # if it isn't already running as a background service

# 2. Run the app
./mvnw spring-boot:run

# 3. Open the web UI
open http://localhost:8080/

# 4. Optional: voice input (see the Voice section below)

# 5. Or talk to the API directly
curl -s localhost:8080/api/v1/health
curl -s -X POST localhost:8080/api/v1/chat \
  -H 'Content-Type: application/json' \
  -d '{"userId":"user-1","message":"I really enjoy gardening, but I feel lonely today"}'
```

Without Ollama running, `/chat` returns **503**. Crisis messages still get the escalation reply,
because that path never calls the LLM.

## Web UI

A single-page chat UI is served at `http://localhost:8080/` (no separate frontend build). It has a landing page,
a short description, the app name and logo on the main page, a time-based greeting, suggested prompts above a centred chat box, light/dark/system theme (Settings in the sidebar), a collapsible sidebar with new chat and search (5 recent chats shown, then "Show more"; rename, pin and delete per chat),
generic error handling and an AI disclaimer. Chat history is stored in the browser. See [10-UI](docs/10-UI.md).

## Voice input (optional)

The microphone button records speech and turns it into text in the input box. The user presses Send. Transcription uses
[whisper.cpp](https://github.com/ggml-org/whisper.cpp) (MIT licence), which runs locally, so audio never leaves the machine.

```bash
brew install whisper-cpp
curl -L -o ggml-base.en.bin https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.en.bin
whisper-server -m ggml-base.en.bin --host 127.0.0.1 --port 8081
```

Without it, everything else works and the microphone shows a friendly error. Details: [11-Voice](docs/11-Voice.md).

## Tests

```bash
./mvnw test
```

The tests don't need Ollama or whisper.cpp. The LLM is replaced by a fake, or by a local HTTP stub for `OllamaClient`.

## Configuration (environment variables)

| Variable                  | Default                  | Purpose                                         |
|---------------------------|--------------------------|-------------------------------------------------|
| `LLM_PROVIDER`            | `ollama`                 | `ollama` or `openai`                            |
| `OLLAMA_BASE_URL`         | `http://localhost:11434` | Ollama server                                   |
| `OLLAMA_MODEL`            | `llama3.2:3b`            | Local model                                     |
| `OPENAI_API_KEY`          | (none)                   | Required only when `LLM_PROVIDER=openai`        |
| `WHISPER_BASE_URL`        | `http://localhost:8081`  | whisper.cpp server for voice input              |
| `SPEECH_LANGUAGE`         | `en`                     | `en`, or `auto` with a multilingual model       |
| `OPENAI_MODEL`            | `gpt-4.1-mini`           | Hosted model                                    |
| `LLM_MAX_RESPONSE_TOKENS` | `256`                    | Reply token cap                                 |
| `EMERGENCY_NUMBER`        | `112`                    | Shown in crisis replies                         |
| `SERVER_ADDRESS`          | `127.0.0.1`              | Change only behind an authenticating gateway    |
| `SERVER_PORT`             | `8080`                   |                                                 |
| `APP_LOG_LEVEL`           | `INFO`                   | `DEBUG` also logs token counts (never message text) |

Never put secrets in `application.yaml`. Use environment variables.

## Documentation

| Doc | Topic |
|-----|-------|
| [01-Architecture](docs/01-Architecture.md) | Objectives |
| [02-API](docs/02-API.md) | REST contract |
| [03-Agent](docs/03-Agent.md) | Workflow |
| [04-Prompts](docs/04-Prompts.md) | Prompt structure |
| [05-Memory](docs/05-Memory.md) | Short- and long-term memory |
| [06-Emotion](docs/06-Emotion.md) | Emotion detection |
| [07-Safety](docs/07-Safety.md) | Safety rules and security measures |
| [08-LLM-Abstraction](docs/08-LLM-Abstraction.md) | Providers, model choice, token use |
| [09-Agent-Orchestration](docs/09-Agent-Orchestration.md) | How the pieces fit together |
| [10-UI](docs/10-UI.md) | Web UI: features, design decisions, test checklist |
| [11-Voice](docs/11-Voice.md) | Voice input: speech-to-text choice, flow, setup, privacy |
