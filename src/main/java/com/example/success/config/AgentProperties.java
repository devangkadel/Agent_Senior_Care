package com.example.success.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Agent behaviour limits bound from {@code agent.*}. Every in-memory structure is bounded so a
 * single client (or many fake user ids) cannot exhaust the heap.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "agent")
public class AgentProperties {

    /** Messages (user + assistant) kept per user in short-term memory. */
    @Min(2)
    @Max(200)
    private int maxStoredMessagesPerUser = 40;

    /** Most recent messages sent to the LLM as context; keeps prompt tokens low. */
    @Min(0)
    @Max(50)
    private int historyWindow = 6;

    /** Long-term facts remembered per user. */
    @Min(0)
    @Max(100)
    private int maxFactsPerUser = 20;

    /** Users kept in memory before the least recently active one is evicted. */
    @Min(1)
    @Max(100_000)
    private int maxUsers = 1_000;

    /** Emergency number shown in crisis replies. 112 works in India, the EU and on most mobile networks. */
    @NotBlank
    @Pattern(regexp = "[0-9+ ]{2,20}")
    private String emergencyNumber = "112";
}
