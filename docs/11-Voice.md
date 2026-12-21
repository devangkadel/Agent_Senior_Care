# Voice Input (Speech to Text)

## Goal

Let the user speak instead of type. The user clicks the microphone, speaks, clicks stop. The transcript appears in the
input box. The user then reviews it and presses Send. Nothing is auto-submitted.

## Choice: whisper.cpp (open source, runs locally)

| Option | Licence | Verdict |
|--------|---------|---------|
| Browser Web Speech API | Not open source. Chrome sends audio to Google. Missing in Firefox. | Rejected: privacy, and not open source. |
| Vosk | Apache 2.0 | Works, but needs a Java native dependency and gives lower accuracy. |
| **whisper.cpp + OpenAI Whisper models** | **MIT (code and models)** | **Chosen.** Accurate, fast on a laptop CPU, no Java dependency, audio never leaves the machine (same principle as Ollama for the LLM). |
| Hosted speech APIs | Proprietary | Rejected: voices are personal data, and the project is local-first. |

No new Maven dependency was added. The backend talks to whisper.cpp with the JDK HTTP client, like it does for Ollama.

## Flow

```
Browser                                   Spring Boot                          whisper.cpp
  mic click ──► MediaRecorder
  stop click ─► decode + resample to
                16 kHz mono 16-bit WAV
                POST /api/v1/transcribe ─► SpeechController
                (multipart, part "audio")   SpeechService: validate WAV, size
                                            WhisperCppClient ─ POST /inference ─► transcribe
                                            clean [BLANK_AUDIO] etc. ◄──────────── {"text": ...}
  text into input box ◄── {"text": ...}
  user edits, clicks Send ─► POST /api/v1/chat   (unchanged)
```

The browser does the conversion so whisper.cpp needs no ffmpeg. whisper.cpp's server reads 16 kHz WAV directly.

## Setup

```bash
# 1. Install whisper.cpp (macOS). Other systems: build from https://github.com/ggml-org/whisper.cpp
brew install whisper-cpp

# 2. Download a model. base.en is about 140 MB and English only. Use "base" for other languages.
curl -L -o ggml-base.en.bin https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.en.bin

# 3. Start the server on port 8081, bound to localhost
whisper-server -m ggml-base.en.bin --host 127.0.0.1 --port 8081

# 4. Run the app as usual
./mvnw spring-boot:run
```

If your install names the binary `server` or `whisper-cpp-server`, use that. Without whisper.cpp running, typing and chat
work as before and the microphone shows a friendly error.

## Configuration

| Variable / property       | Default                 | Purpose                                                      |
|---------------------------|-------------------------|--------------------------------------------------------------|
| `WHISPER_BASE_URL`        | `http://localhost:8081` | whisper.cpp server                                           |
| `SPEECH_LANGUAGE`         | `en`                    | `en` with `base.en`, or `auto` with a multilingual model     |
| `speech.max-audio-bytes`  | `4000000`               | Upload cap, about two minutes of 16 kHz mono 16-bit audio    |
| `speech.read-timeout`     | `60s`                   | Time allowed for transcription                               |
| `spring.servlet.multipart.max-file-size` | `5MB`    | Hard upload limit at the web layer                           |

## Code map

| Class | Role |
|-------|------|
| `controller/SpeechController` | `POST /api/v1/transcribe` |
| `speech/SpeechService` | Validates the WAV (header, 16 kHz, mono, 16-bit, size), calls the engine, strips non-speech markers |
| `speech/SpeechToTextClient` | Interface, so the engine can be swapped |
| `speech/WhisperCppClient` | Multipart call to `/inference` with a known Content-Length |
| `config/SpeechProperties` | `speech.*` settings, validated at startup |
| `exception/GlobalExceptionHandler` | 400 for `InvalidAudioException`, 503 for `SpeechUnavailableException` |

## Privacy and safety

- Audio is processed in memory and never written to disk or logged. Transcript text is never logged. Only status codes are logged.
- Audio never leaves the machine: the whisper.cpp server is local and redirects are disabled.
- Voice text goes through the normal chat path after the user presses Send, so the safety checks in 07-Safety.md still apply.
- The microphone is released as soon as recording stops.
- Microphone access needs a secure context. `http://localhost` counts. A deployed site needs HTTPS.

## Tests

`SpeechServiceTest` (validation, cleaning), `WhisperCppClientTest` (real HTTP against a stub), `SpeechControllerTest` (endpoint).
None need whisper.cpp.
