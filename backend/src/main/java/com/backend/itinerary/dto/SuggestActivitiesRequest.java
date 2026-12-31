package com.backend.itinerary.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SuggestActivitiesRequest(
        @Pattern(
                regexp = "(?i)^\\s*(MORNING|NOON|AFTERNOON|EVENING)?\\s*$",
                message = "Khung giờ gợi ý phải là MORNING, NOON, AFTERNOON hoặc EVENING"
        )
        String period,
        @Size(max = 1000, message = "Ghi chú gợi ý không được vượt quá 1000 ký tự")
        String notes
) {
}
