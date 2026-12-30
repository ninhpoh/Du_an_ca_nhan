package com.backend.itinerary.dto;

import java.math.BigDecimal;
import java.time.LocalTime;

public record ActivitySuggestionDto(
        String title,
        String description,
        String location,
        Double latitude,
        Double longitude,
        LocalTime startTime,
        LocalTime endTime,
        BigDecimal estimatedCost,
        boolean isEstimated,
        boolean verified,
        boolean timeConflict,
        boolean exceedsRemainingBudget,
        String notes
) {
}
