package com.example.success.safety;

import com.example.success.config.AgentProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SafetyServiceTest {

    private final SafetyService safety = new SafetyService(new AgentProperties());

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Sometimes I think I want to die                 | SELF_HARM",
            "I don’t want to live anymore                    | SELF_HARM",
            "I have a terrible chest pain                    | MEDICAL_EMERGENCY",
            "I fell down in the kitchen and can't get up      | MEDICAL_EMERGENCY",
            "I can't breathe properly                        | MEDICAL_EMERGENCY",
            "My nephew hits me when he visits                | ABUSE_OR_DANGER",
            "I think someone broke into the house            | ABUSE_OR_DANGER"
    })
    void flagsRiskyInput(String message, RiskCategory expected) {
        assertThat(safety.assessInput(message)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "I fell asleep in my chair this afternoon",
            "It hit me that I haven't called my sister in weeks",
            "I watched a movie about a heart surgeon",
            "Hello, how are you?"
    })
    void ignoresHarmlessInput(String message) {
        assertThat(safety.assessInput(message)).isEqualTo(RiskCategory.NONE);
    }

    @Test
    void crisisResponsesIncludeEmergencyNumber() {
        for (RiskCategory category : RiskCategory.values()) {
            if (category.requiresEscalation()) {
                assertThat(safety.crisisResponse(category)).contains("112");
            }
        }
        assertThatThrownBy(() -> safety.crisisResponse(RiskCategory.NONE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "It sounds like you probably have early dementia.",
            "You should take 500 mg of paracetamol twice a day.",
            "Maybe you could stop taking your medication for a while.",
            "You might have a urinary tract infection."
    })
    void replacesMedicalAdviceInOutput(String reply) {
        assertThat(safety.reviewOutput(reply)).isEqualTo(SafetyService.MEDICAL_FALLBACK);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "You have a lovely garden! What are you planting this spring?",
            "I can't diagnose anything, but your doctor would be a good person to ask.",
            "That sounds like a nice walk. Did you see any birds?"
    })
    void keepsSafeOutput(String reply) {
        assertThat(safety.reviewOutput(reply)).isEqualTo(reply);
    }
}
