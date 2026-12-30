package com.backend.destination.dto;

import java.math.BigDecimal;
import java.util.List;

public record DestinationDetailDto(
        Long id,
        String name,
        String country,
        String region,
        String description,
        String imageUrl,
        BigDecimal latitude,
        BigDecimal longitude,
        List<PlaceSummaryDto> places
) {
}
