package com.example.success.emotion;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phase 1 emotion detector: keyword rules with simple negation handling.
 *
 * <p>Chosen over an extra LLM call because it costs zero tokens, adds no latency and is fully
 * deterministic and testable. It can be swapped for an LLM- or model-based detector later by
 * providing another {@link EmotionDetector} bean.</p>
 */
@Component
public class KeywordEmotionDetector implements EmotionDetector {

    /** Insertion order is the tie-break priority: distress outranks positive emotions. */
    private static final Map<Emotion, List<String>> KEYWORDS = new LinkedHashMap<>();

    static {
        KEYWORDS.put(Emotion.ANXIOUS, List.of("anxious", "worried", "worry", "worrying", "scared", "afraid",
                "nervous", "panic", "frightened", "fear", "stressed", "uneasy"));
        KEYWORDS.put(Emotion.SAD, List.of("sad", "unhappy", "depressed", "feeling down", "feel down",
                "feeling low", "feel low", "crying", "cry", "miss", "missing", "grief", "grieving",
                "heartbroken", "upset", "hopeless"));
        KEYWORDS.put(Emotion.LONELY, List.of("lonely", "alone", "lonesome", "isolated", "no one",
                "nobody", "by myself", "no friends", "left out"));
        KEYWORDS.put(Emotion.ANGRY, List.of("angry", "annoyed", "furious", "frustrated", "irritated",
                "mad", "fed up", "hate"));
        KEYWORDS.put(Emotion.HAPPY, List.of("happy", "glad", "great", "wonderful", "joy", "excited",
                "lovely", "delighted", "good day", "cheerful", "grateful", "thankful"));
    }

    private static final Map<Emotion, Pattern> PATTERNS = new EnumMap<>(Emotion.class);

    static {
        KEYWORDS.forEach((emotion, words) -> PATTERNS.put(emotion, Pattern.compile(
                "\\b(" + String.join("|", words.stream().map(Pattern::quote).toList()) + ")\\b")));
    }

    /** "not", "never" or an "n't" contraction up to two words before the keyword. */
    private static final Pattern NEGATION_BEFORE = Pattern.compile(
            "(\\bnot|\\bnever|n't|\\bno longer)\\s+(\\w+\\s+)?$");

    @Override
    public Emotion detect(String message) {
        if (message == null || message.isBlank()) {
            return Emotion.NEUTRAL;
        }
        String text = message.toLowerCase(Locale.ROOT).replace('’', '\'');

        Emotion best = Emotion.NEUTRAL;
        int bestScore = 0;
        for (Emotion emotion : KEYWORDS.keySet()) {
            int score = countNonNegatedMatches(PATTERNS.get(emotion), text);
            if (score > bestScore) {
                best = emotion;
                bestScore = score;
            }
        }
        return best;
    }

    private static int countNonNegatedMatches(Pattern pattern, String text) {
        int count = 0;
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            String before = text.substring(Math.max(0, matcher.start() - 25), matcher.start());
            if (!NEGATION_BEFORE.matcher(before).find()) {
                count++;
            }
        }
        return count;
    }
}
