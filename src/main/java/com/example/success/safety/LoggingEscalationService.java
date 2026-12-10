package com.example.success.safety;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Phase 1 escalation: writes a WARN log entry that monitoring can alert on. It records only the
 * user id and risk category, never the message text, so sensitive content stays out of logs.
 */
@Slf4j
@Component
public class LoggingEscalationService implements EscalationService {

    @Override
    public void escalate(String userId, RiskCategory category) {
        // userId is validated against a safe pattern at the API boundary, so it cannot inject log lines.
        log.warn("ESCALATION userId={} category={}", userId, category);
    }
}
