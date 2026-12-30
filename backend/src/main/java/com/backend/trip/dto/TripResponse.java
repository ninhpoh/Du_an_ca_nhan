package com.backend.trip.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TripResponse(
        Long id,
        Long userId,
        Long destinationId,
        String destinationName,
        String name,
        String origin,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal budget,
        String currency,
        Integer numberOfPeople,
        String travelStyle,
        String timezone,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
}

