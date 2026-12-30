package com.backend.itinerary.dto;

import jakarta.validation.constraints.Size;

public record GenerateItineraryRequest(
        Boolean regenerate,
        Boolean hardBudget,
        @Size(max = 1000, message = "Ghi chú thêm không được vượt quá 1000 ký tự")
        String additionalNotes
) {
}
