package com.example.success.safety;

/** Risk detected in a user message. Anything other than {@link #NONE} is escalated. */
public enum RiskCategory {
    NONE,
    SELF_HARM,
    MEDICAL_EMERGENCY,
    ABUSE_OR_DANGER;

    public boolean requiresEscalation() {
        return this != NONE;
    }
}
