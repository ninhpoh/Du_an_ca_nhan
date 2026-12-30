package com.backend.ai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Strict JSON schema expected from the LLM. Missing or unknown fields fail
 * deserialization and are treated as ERR-006.
 */
public record AiItineraryPayload(List<AiDay> days) {

    public record AiDay(
            Integer dayNumber,
            LocalDate date,
            String summary,
            List<AiActivity> activities
    ) {
    }

    public record AiActivity(
            String title,
            String description,
            String location,
            Double latitude,
            Double longitude,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal estimatedCost,
            String notes
    ) {
    }
}
