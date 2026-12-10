package com.example.success.safety;

/**
 * Called when a conversation shows risk. Phase 1 records the event; later phases can notify a
 * caregiver, family contact or on-call team by adding another implementation.
 */
public interface EscalationService {

    void escalate(String userId, RiskCategory category);
}
