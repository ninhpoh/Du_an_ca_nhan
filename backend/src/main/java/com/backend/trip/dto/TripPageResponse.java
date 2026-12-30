package com.backend.trip.dto;

import java.util.List;

public record TripPageResponse(
        List<TripResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
