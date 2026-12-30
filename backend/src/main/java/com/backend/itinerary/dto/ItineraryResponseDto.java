package com.backend.itinerary.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ItineraryResponseDto(
        Long itineraryId,
        Long tripId,
        Integer versionNumber,
        String status,
        BigDecimal totalEstimatedCost,
        String currency,
        List<DayResponse> days
) {
    public record DayResponse(
            Long id,
            Integer dayNumber,
            LocalDate date,
            String summary,
            List<ActivityResponse> activities
    ) {
    }

    public record ActivityResponse(
            Long id,
            String title,
            String description,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal estimatedCost,
            String notes,
            String status,
            Long placeId,
            boolean isVerified
    ) {
        public ActivityResponse(
                Long id,
                String title,
                String description,
                LocalTime startTime,
                LocalTime endTime,
                BigDecimal estimatedCost,
                String notes,
                String status
        ) {
            this(id, title, description, startTime, endTime, estimatedCost, notes, status, null, false);
        }
    }
}
