package com.example.success.speech;

import com.example.success.config.SpeechProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpeechServiceTest {

    private final SpeechProperties props = new SpeechProperties();

    private SpeechService serviceReturning(String transcript) {
        return new SpeechService(wav -> transcript, props);
    }

    @Test
    void returnsCleanedTranscript() {
        assertThat(serviceReturning(" Hello   there.\n").transcribe(WavFixtures.valid())).isEqualTo("Hello there.");
    }

    @Test
    void removesNonSpeechMarkers() {
        assertThat(serviceReturning(" [BLANK_AUDIO]").transcribe(WavFixtures.valid())).isEmpty();
        assertThat(serviceReturning("(music) I like tea [ Silence ]").transcribe(WavFixtures.valid())).isEqualTo("I like tea");
    }

    @Test
    void rejectsEmptyAndNonWavAudio() {
        SpeechService service = serviceReturning("x");
        assertThatThrownBy(() -> service.transcribe(new byte[0])).isInstanceOf(InvalidAudioException.class);
        assertThatThrownBy(() -> service.transcribe(new byte[200])).isInstanceOf(InvalidAudioException.class)
                .hasMessageContaining("WAV");
    }

    @Test
    void rejectsWrongSampleRateChannelsOrBitDepth() {
        SpeechService service = serviceReturning("x");
        assertThatThrownBy(() -> service.transcribe(WavFixtures.wav(44_100, 1, 16, 1000))).isInstanceOf(InvalidAudioException.class);
        assertThatThrownBy(() -> service.transcribe(WavFixtures.wav(16_000, 2, 16, 1000))).isInstanceOf(InvalidAudioException.class);
        assertThatThrownBy(() -> service.transcribe(WavFixtures.wav(16_000, 1, 8, 1000))).isInstanceOf(InvalidAudioException.class);
    }

    @Test
    void rejectsTooLargeAudio() {
        props.setMaxAudioBytes(32_000);
        assertThatThrownBy(() -> serviceReturning("x").transcribe(WavFixtures.wav(16_000, 1, 16, 40_000)))
                .isInstanceOf(InvalidAudioException.class).hasMessageContaining("too long");
    }
}
