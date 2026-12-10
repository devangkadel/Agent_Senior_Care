package com.example.success.memory;

import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Selective long-term memory (docs/05-Memory.md, "Long-Term Goal"): keeps meaningful facts such
 * as family, hobbies, routines and birthdays, and ignores greetings and one-off questions.
 *
 * <p>Rule-based on purpose: zero tokens, deterministic. Facts are later placed in the system
 * prompt, so captured text is restricted to a few plain words (letters, digits, spaces,
 * apostrophes, hyphens). That way a user message cannot add instructions to the prompt through
 * memory.</p>
 */
@Component
public class FactExtractor {

    /** A short run of plain words, ending at punctuation or a conjunction. */
    private static final String PHRASE = "([a-z0-9' -]{2,40}?)(?=\\s*(?:[.,!?;:]|\\band\\b|\\bbut\\b|\\bbecause\\b|$))";

    /** Captures that carry no lasting information ("I like it", "I love you"). */
    private static final Set<String> MEANINGLESS = Set.of(
            "it", "that", "this", "these", "those", "you", "them", "him", "her", "to", "the", "a", "an");

    /** Words typical of prompt-injection attempts. A fact containing any of them is dropped. */
    private static final Pattern INSTRUCTION_LIKE = Pattern.compile(
            "\\b(ignor\\w*|instruction\\w*|prompt\\w*|system|rules?|pretend\\w*|assistant|reveal\\w*"
                    + "|override\\w*|jailbreak\\w*|disregard\\w*|forget\\w*|roleplay\\w*|act as)\\b");

    private record Rule(Pattern pattern, String template) {
    }

    private static final List<Rule> RULES = List.of(
            new Rule(Pattern.compile("\\bi (?:really |truly )?(?:love|like|enjoy) " + PHRASE),
                    "The user enjoys %s."),
            new Rule(Pattern.compile("\\bmy (?:favourite|favorite) ([a-z]{2,20}) is " + PHRASE),
                    "The user's favourite %s is %s."),
            new Rule(Pattern.compile("\\bi have (a|an|one|two|three|four|five|six|seven|eight|nine|ten|\\d{1,2}) "
                    + "((?:grand)?(?:children|child|kids|kid|daughters?|sons?|grandsons?|granddaughters?)"
                    + "|cats?|dogs?|pets?|sisters?|brothers?)\\b"),
                    "The user has %s %s."),
            new Rule(Pattern.compile("\\bmy (daughter|son|wife|husband|grandson|granddaughter|sister|brother"
                    + "|friend|neighbour|neighbor|dog|cat)(?:'s name is| is called| is named) ([a-z][a-z' -]{1,30}?)"
                    + "(?=\\s*(?:[.,!?;:]|\\band\\b|$))"),
                    "The user's %s is called %s."),
            new Rule(Pattern.compile("\\bmy birthday is (?:on )?" + PHRASE),
                    "The user's birthday is %s."),
            new Rule(Pattern.compile("\\bi (?:usually |always |often )?(walk|go for a walk|garden|read|paint|cook|knit|pray|swim)"
                    + " (?:every|each) (morning|afternoon|evening|day|night|week)\\b"),
                    "The user likes to %s every %s.")
    );

    public Set<String> extract(String message) {
        Set<String> facts = new LinkedHashSet<>();
        if (message == null || message.isBlank()) {
            return facts;
        }
        String text = message.toLowerCase(Locale.ROOT).replace('’', '\'');
        for (Rule rule : RULES) {
            Matcher matcher = rule.pattern().matcher(text);
            while (matcher.find()) {
                Object[] groups = new Object[matcher.groupCount()];
                boolean valid = true;
                for (int i = 0; i < groups.length; i++) {
                    String group = sanitize(matcher.group(i + 1));
                    if (group.isEmpty()) {
                        valid = false;
                        break;
                    }
                    groups[i] = group;
                }
                if (valid) {
                    facts.add(String.format(Locale.ROOT, rule.template(), groups));
                }
            }
        }
        return facts;
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replaceAll("[^a-z0-9' -]", " ").replaceAll("\\s+", " ").strip();
        // Up to 6 words: enough for "gardening with my grandson", too short to carry instructions.
        String[] words = cleaned.split(" ");
        if (words.length > 6 || MEANINGLESS.contains(cleaned) || INSTRUCTION_LIKE.matcher(cleaned).find()) {
            return "";
        }
        return cleaned;
    }
}
