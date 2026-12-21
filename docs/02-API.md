# REST APIs

## Base URL

`/api/v1`. The server listens on `127.0.0.1:8080` by default (see Security in 07-Safety.md).

All responses are JSON. Errors use RFC 9457 Problem Details (`application/problem+json`).

---

## GET /health

Liveness check. Reveals no version, model or configuration details.

**200 OK**

```json
{ "status": "UP" }
```

---

## POST /chat

Send a user message and get the companion's reply.

### Request

`Content-Type: application/json`

| Field     | Type   | Rules                                                         |
|-----------|--------|---------------------------------------------------------------|
| `userId`  | string | Required. 1-64 characters: letters, digits, `_`, `-`.         |
| `message` | string | Required, not blank, at most 1000 characters.                 |

```json
{ "userId": "user-1", "message": "I feel lonely today" }
```

### 200 OK

| Field       | Type    | Meaning                                                                  |
|-------------|---------|--------------------------------------------------------------------------|
| `response`  | string  | The assistant's reply.                                                   |
| `emotion`   | string  | Detected emotion: `SAD`, `LONELY`, `ANXIOUS`, `ANGRY`, `HAPPY`, `NEUTRAL`. |
| `escalated` | boolean | `true` when risk was detected. The reply is then a fixed safety message. |

```json
{
  "response": "I'm sorry you're feeling lonely today. Would you like to tell me about your morning?",
  "emotion": "LONELY",
  "escalated": false
}
```

### Errors

| Status | When                                              | Body                                                              |
|--------|---------------------------------------------------|-------------------------------------------------------------------|
| 400    | Validation failed, malformed JSON, unreadable text | Problem Details. `errors` maps field to rule (input is never echoed back). |
| 415    | Content-Type is not `application/json`            | Problem Details                                                   |
| 503    | The LLM is unreachable or returned nothing        | Problem Details with a friendly `detail` to show to the user      |
| 500    | Unexpected error                                  | Generic Problem Details, no internals                             |

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed",
  "instance": "/api/v1/chat",
  "errors": { "userId": "must be 1-64 characters: letters, digits, '_' or '-'" }
}
```

---

## Web UI usage

The bundled UI (10-UI.md) calls `POST /chat` with `userId` set to a per-chat id, so each chat has separate memory.
It treats every non-2xx response, network failure or empty `response` as one generic error and does not display `detail`.

---

## POST /transcribe

Voice input. Turns a short recording into text. The text is only returned. It is not sent to the chat agent, so the
user can read and edit it, then send it with `POST /chat`.

### Request

`Content-Type: multipart/form-data` with one part:

| Part    | Type | Rules                                                                                      |
|---------|------|--------------------------------------------------------------------------------------------|
| `audio` | file | Required. WAV, **16 kHz, mono, 16-bit PCM**. At most `speech.max-audio-bytes` (4 MB, about two minutes). |

The web UI records in the browser and converts to this format before uploading.

### 200 OK

```json
{ "text": "I like gardening, but I feel lonely." }
```

`text` is empty when no speech was detected. Silence and noise markers such as `[BLANK_AUDIO]` are removed.

### Errors

| Status | When                                                         | Body                                                       |
|--------|--------------------------------------------------------------|------------------------------------------------------------|
| 400    | Missing part, not a WAV, wrong format, too large             | Problem Details with a safe `detail`                       |
| 415    | Content-Type is not `multipart/form-data`                    | Problem Details                                            |
| 503    | The speech engine (whisper.cpp) is unreachable or failed     | Problem Details with a friendly `detail`                   |
| 500    | Unexpected error                                             | Generic Problem Details                                    |
