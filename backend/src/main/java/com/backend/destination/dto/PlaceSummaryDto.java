package com.backend.destination.dto;

import java.math.BigDecimal;

public record PlaceSummaryDto(
        Long id,
        String name,
        String category,
        String description,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        String openingHours,
        BigDecimal estimatedCost,
        boolean isVerified
) {
}
