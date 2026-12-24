package com.backend.place.dto;

public record PlaceSearchResultDto(
        String name,
        String address,
        double lat,
        double lng
) {
}
