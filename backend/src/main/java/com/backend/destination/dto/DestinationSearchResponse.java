package com.backend.destination.dto;

import java.util.List;

public record DestinationSearchResponse(
        List<DestinationSummaryDto> items,
        int page,
        int size,
        long totalElements,
        boolean externalDegraded
) {
}
