package com.example.success.emotion;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class KeywordEmotionDetectorTest {

    private final KeywordEmotionDetector detector = new KeywordEmotionDetector();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "I feel lonely today                      | LONELY",
            "Nobody visits me anymore                 | LONELY",
            "I am so sad, I miss my husband           | SAD",
            "I'm worried about my appointment         | ANXIOUS",
            "I'm really frustrated with this phone    | ANGRY",
            "What a wonderful day, I'm so happy       | HAPPY",
            "What time is it?                         | NEUTRAL",
            "I sat down to read the paper              | NEUTRAL"
    })
    void detectsDominantEmotion(String message, Emotion expected) {
        assertThat(detector.detect(message)).isEqualTo(expected);
    }

    @Test
    void negatedKeywordIsIgnored() {
        assertThat(detector.detect("I'm not happy today")).isEqualTo(Emotion.NEUTRAL);
        assertThat(detector.detect("I don’t feel lonely anymore")).isEqualTo(Emotion.NEUTRAL);
    }

    @Test
    void distressWinsTiesOverPositiveEmotion() {
        assertThat(detector.detect("I'm happy but also worried")).isEqualTo(Emotion.ANXIOUS);
    }

    @Test
    void blankIsNeutral() {
        assertThat(detector.detect("  ")).isEqualTo(Emotion.NEUTRAL);
        assertThat(detector.detect(null)).isEqualTo(Emotion.NEUTRAL);
    }
}
