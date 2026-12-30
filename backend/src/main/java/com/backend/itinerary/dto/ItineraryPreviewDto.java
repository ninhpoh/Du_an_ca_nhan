package com.backend.itinerary.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ItineraryPreviewDto(
        Long tripId,
        BigDecimal totalEstimatedCost,
        String currency,
        boolean isEstimated,
        boolean budgetExceeded,
        boolean hardBudget,
        List<PreviewDay> days
) {
    public record PreviewDay(
            Integer dayNumber,
            LocalDate date,
            String summary,
            List<PreviewActivity> activities
    ) {
    }

    public record PreviewActivity(
            String title,
            String description,
            String location,
            Double latitude,
            Double longitude,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal estimatedCost,
            String notes,
            boolean verified
    ) {
    }
}
