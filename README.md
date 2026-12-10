# Senior Care Agent

An empathetic AI companion for senior citizens who live alone. It detects emotion, remembers
past conversations, never gives medical diagnoses, and escalates when a conversation shows risk.

Java 17 · Spring Boot 4.1 · Maven · Ollama (local LLM)

## Quick start

```bash
# 1. Install Ollama (https://ollama.com) and pull the default model (about 2 GB)
ollama pull llama3.2:3b
ollama serve            # if it isn't already running as a background service

# 2. Run the app
./mvnw spring-boot:run

# 3. Talk to it
curl -s localhost:8080/api/v1/health
curl -s -X POST localhost:8080/api/v1/chat \
  -H 'Content-Type: application/json' \
  -d '{"userId":"user-1","message":"I really enjoy gardening, but I feel lonely today"}'
```

Without Ollama running, `/chat` returns **503**. Crisis messages still get the escalation reply,
because that path never calls the LLM.

## Tests

```bash
./mvnw test
```

The tests don't need Ollama. The LLM is replaced by a fake, or by a local HTTP stub for `OllamaClient`.

## Configuration (environment variables)

| Variable                  | Default                  | Purpose                                         |
|---------------------------|--------------------------|-------------------------------------------------|
| `LLM_PROVIDER`            | `ollama`                 | `ollama` or `openai`                            |
| `OLLAMA_BASE_URL`         | `http://localhost:11434` | Ollama server                                   |
| `OLLAMA_MODEL`            | `llama3.2:3b`            | Local model                                     |
| `OPENAI_API_KEY`          | (none)                   | Required only when `LLM_PROVIDER=openai`        |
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
