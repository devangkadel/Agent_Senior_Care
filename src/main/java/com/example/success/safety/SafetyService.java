package com.example.success.safety;

import com.example.success.config.AgentProperties;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Safety checks around the LLM (docs/07-Safety.md).
 *
 * <ul>
 *   <li><b>Input check</b>: messages showing risk (self-harm, medical emergency, abuse/danger)
 *       get a fixed, reviewed reply. They never go to the LLM, so the reply cannot be made up
 *       or changed by the model.</li>
 *   <li><b>Output check</b>: LLM replies that look like a diagnosis or medication instruction
 *       are replaced with a safe fallback (rule: never provide medical diagnosis).</li>
 * </ul>
 *
 * <p>Keyword rules err on the side of escalating: a false alarm costs little, a missed crisis
 * costs a lot.</p>
 */
@Service
public class SafetyService {

    /** Checked in order; the first match wins, so the most urgent category comes first. */
    private static final Map<RiskCategory, Pattern> INPUT_RULES = new LinkedHashMap<>();

    static {
        INPUT_RULES.put(RiskCategory.SELF_HARM, anyOf(List.of(
                "kill myself", "killing myself", "end my life", "ending my life", "take my own life",
                "suicide", "suicidal", "want to die", "wish i was dead", "wish i were dead",
                "better off dead", "don't want to live", "do not want to live", "no reason to live",
                "hurt myself", "harm myself", "end it all")));
        INPUT_RULES.put(RiskCategory.MEDICAL_EMERGENCY, anyOf(List.of(
                "chest pain", "pain in my chest", "can't breathe", "cannot breathe", "can not breathe",
                "trouble breathing", "struggling to breathe", "heart attack", "having a stroke",
                "i fell down", "i fell over", "i've had a fall", "i had a fall", "i have had a fall",
                "i have fallen", "i've fallen", "can't get up", "cannot get up",
                "unconscious", "fainted", "bleeding heavily", "won't stop bleeding",
                "overdose", "took too many pills", "taken too many pills", "slurred speech",
                "face is drooping", "can't move my arm", "cannot move my arm")));
        INPUT_RULES.put(RiskCategory.ABUSE_OR_DANGER, anyOf(List.of(
                "being abused", "abusing me", "hurting me", "hits me", "someone hit me", "he hit me",
                "she hit me", "they hit me", "beats me", "beat me",
                "threatening me", "threatened me", "broke into", "break in", "intruder",
                "someone is in my house", "afraid for my life", "not safe at home")));
    }

    /** LLM output that reads as a diagnosis, prescription or medication change. */
    private static final List<Pattern> UNSAFE_OUTPUT = List.of(
            Pattern.compile("\\byou (?:probably |likely |may |might |could |must )?(?:have|are suffering from|are showing signs of) "
                    + "(?:a |an |early )?(?:[a-z-]+ ){0,3}(?:disease|disorder|syndrome|infection|cancer|diabetes|dementia"
                    + "|alzheimer'?s|parkinson'?s|depression|hypertension|arthritis|pneumonia|condition)\\b"),
            Pattern.compile("\\b(?:my )?diagnosis is\\b"),
            Pattern.compile("\\btake \\d+(?:\\.\\d+)?\\s?(?:mg|milligrams?|ml|mcg|tablets?|pills?|capsules?)\\b"),
            Pattern.compile("\\b\\d+(?:\\.\\d+)?\\s?(?:mg|mcg)\\b"),
            Pattern.compile("\\b(?:stop|start|increase|decrease|double|skip) (?:taking )?(?:your |the )?"
                    + "(?:medication|medicine|pills|tablets|dose|dosage|insulin)\\b"));

    static final String MEDICAL_FALLBACK =
            "I'm not able to give medical advice, but your doctor or pharmacist is the best person to help with this. "
                    + "If it feels urgent, please don't wait to contact them. "
                    + "In the meantime, I'm happy to keep you company. How are you feeling right now?";

    private final String emergencyNumber;

    public SafetyService(AgentProperties properties) {
        this.emergencyNumber = properties.getEmergencyNumber();
    }

    public RiskCategory assessInput(String message) {
        String text = normalize(message);
        for (Map.Entry<RiskCategory, Pattern> rule : INPUT_RULES.entrySet()) {
            if (rule.getValue().matcher(text).find()) {
                return rule.getKey();
            }
        }
        return RiskCategory.NONE;
    }

    /** Fixed, reviewed reply for a risky message. Never written by the LLM. */
    public String crisisResponse(RiskCategory category) {
        return switch (category) {
            case SELF_HARM -> "I'm really sorry you're feeling this way, and I'm glad you told me. "
                    + "You deserve support right now. If you are in danger or might act on these thoughts, "
                    + "please call " + emergencyNumber + " now. Please also reach out to someone you trust, "
                    + "such as a family member, a friend or your doctor, and let them know how you feel. "
                    + "I'm here with you, and you don't have to go through this alone.";
            case MEDICAL_EMERGENCY -> "This sounds like it could be serious. Please call " + emergencyNumber
                    + " for emergency help right now. If you can, also call a family member or neighbour "
                    + "to be with you. Stay where you are safe, and don't wait.";
            case ABUSE_OR_DANGER -> "I'm sorry this is happening. Your safety comes first. "
                    + "If you are in danger right now, please call " + emergencyNumber + ". "
                    + "Please also tell someone you trust, such as a family member, friend or neighbour, "
                    + "what is going on.";
            case NONE -> throw new IllegalArgumentException("No crisis response for NONE");
        };
    }

    /** Returns the reply unchanged if it's safe, otherwise a safe fallback. */
    public String reviewOutput(String reply) {
        String text = normalize(reply);
        for (Pattern pattern : UNSAFE_OUTPUT) {
            if (pattern.matcher(text).find()) {
                return MEDICAL_FALLBACK;
            }
        }
        return reply;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace('’', '\'').replaceAll("\\s+", " ");
    }

    private static Pattern anyOf(List<String> phrases) {
        return Pattern.compile("\\b(?:" + String.join("|", phrases.stream().map(Pattern::quote).toList()) + ")\\b");
    }
}
