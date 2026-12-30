package com.backend.destination.dto;

import java.math.BigDecimal;

public record DestinationSummaryDto(
        Long id,
        String name,
        String country,
        String region,
        String description,
        String imageUrl,
        BigDecimal latitude,
        BigDecimal longitude,
        String source
) {
}
