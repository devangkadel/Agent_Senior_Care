package com.example.success.speech;

/** Turns a recording into text. Swap the implementation to change the speech engine. */
public interface SpeechToTextClient {

    /**
     * @param wav 16 kHz, mono, 16-bit PCM WAV bytes (already validated)
     * @return the raw transcript, possibly empty
     * @throws SpeechUnavailableException when the engine is unreachable or fails
     */
    String transcribe(byte[] wav);
}
