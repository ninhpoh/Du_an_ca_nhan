package com.backend.ai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Sanitized trip context sent to the LLM. It must never contain PII such as
 * user email, password hash or account identifiers.
 */
public record AiTripContext(
        String destinationName,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal budget,
        String currency,
        Integer numberOfPeople,
        String travelStyle,
        List<String> interests,
        String additionalNotes,
        boolean hardBudget,
        String timezone
) {
}
