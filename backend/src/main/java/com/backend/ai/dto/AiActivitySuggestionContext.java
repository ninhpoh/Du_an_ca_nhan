package com.backend.ai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Sanitized context for suggesting supplementary activities on a specific itinerary day.
 * Never includes PII such as email, userId, or account identifiers.
 */
public record AiActivitySuggestionContext(
        AiTripContext tripContext,
        Integer dayNumber,
        LocalDate dayDate,
        List<ExistingActivitySlot> existingActivities,
        String preferredPeriod,
        String additionalNotes,
        BigDecimal remainingBudget
) {
    public AiActivitySuggestionContext(
            AiTripContext tripContext,
            Integer dayNumber,
            LocalDate dayDate,
            List<ExistingActivitySlot> existingActivities,
            String preferredPeriod,
            String additionalNotes
    ) {
        this(tripContext, dayNumber, dayDate, existingActivities, preferredPeriod, additionalNotes, null);
    }

    public record ExistingActivitySlot(
            String title,
            LocalTime startTime,
            LocalTime endTime
    ) {
    }
}
