package com.example.success.speech;

import com.example.success.config.SpeechProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Validates a recording, sends it to the speech engine and cleans the transcript. Never logs transcript text. */
@Service
@RequiredArgsConstructor
public class SpeechService {

    private static final int HEADER_BYTES = 44;
    private static final int SAMPLE_RATE = 16_000;
    /** Whisper marks silence and noise as [BLANK_AUDIO], [ Silence ], (music) and similar. */
    private static final Pattern NON_SPEECH = Pattern.compile("\\[[^\\]]*]|\\([^)]{1,30}\\)");

    private final SpeechToTextClient client;
    private final SpeechProperties properties;

    /** @return the cleaned transcript, empty when no speech was found */
    public String transcribe(byte[] wav) {
        validate(wav);
        String raw = client.transcribe(wav);
        return NON_SPEECH.matcher(raw).replaceAll(" ").replaceAll("\\s+", " ").strip();
    }

    /** Accepts only canonical 16 kHz, mono, 16-bit PCM WAV, which is what the UI produces and the engine needs. */
    void validate(byte[] wav) {
        if (wav == null || wav.length == 0) {
            throw new InvalidAudioException("No audio was received.");
        }
        if (wav.length > properties.getMaxAudioBytes()) {
            throw new InvalidAudioException("The recording is too long. Please keep it under two minutes.");
        }
        if (wav.length <= HEADER_BYTES || !ascii(wav, 0, "RIFF") || !ascii(wav, 8, "WAVE") || !ascii(wav, 12, "fmt ")) {
            throw new InvalidAudioException("Audio must be a WAV file.");
        }
        ByteBuffer b = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        boolean ok = b.getShort(20) == 1 && b.getShort(22) == 1 && b.getInt(24) == SAMPLE_RATE && b.getShort(34) == 16;
        if (!ok) {
            throw new InvalidAudioException("Audio must be 16 kHz, mono, 16-bit WAV.");
        }
    }

    private static boolean ascii(byte[] data, int offset, String expected) {
        return new String(data, offset, expected.length(), StandardCharsets.US_ASCII).equals(expected);
    }
}
