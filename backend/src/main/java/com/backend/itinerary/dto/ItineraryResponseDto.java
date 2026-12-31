package com.backend.itinerary.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ItineraryResponseDto(
        Long itineraryId,
        Long tripId,
        boolean hasItinerary,
        Integer currentVersion,
        Integer versionNumber,
        String status,
        BigDecimal totalEstimatedCost,
        BigDecimal budget,
        String currency,
        boolean budgetExceeded,
        boolean isEstimated,
        String timezone,
        List<DayResponse> days
) {
    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";

    public ItineraryResponseDto(
            Long itineraryId,
            Long tripId,
            Integer versionNumber,
            String status,
            BigDecimal totalEstimatedCost,
            String currency,
            List<DayResponse> days
    ) {
        this(
                itineraryId,
                tripId,
                itineraryId != null,
                versionNumber,
                versionNumber,
                status,
                totalEstimatedCost,
                null,
                currency,
                false,
                true,
                DEFAULT_TIMEZONE,
                days
        );
    }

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
            String location,
            Double latitude,
            Double longitude,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal estimatedCost,
            boolean isEstimated,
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
            this(id, title, description, null, null, null, startTime, endTime, estimatedCost, true, notes, status, null, false);
        }

        public ActivityResponse(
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
            this(id, title, description, null, null, null, startTime, endTime, estimatedCost, true, notes, status, placeId, isVerified);
        }
    }
}
