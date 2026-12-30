package com.backend.itinerary.dto;

import com.backend.ai.dto.AiItineraryPayload;
import jakarta.validation.constraints.NotNull;

public record ConfirmItineraryRequest(
        @NotNull(message = "Dữ liệu lịch trình không được để trống")
        AiItineraryPayload itinerary
) {
}
