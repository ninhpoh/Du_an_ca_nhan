package com.backend.itinerary.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ReorderActivitiesRequest(
        @NotEmpty(message = "Danh sách thứ tự hoạt động không được để trống")
        List<@NotNull(message = "ID hoạt động không được để trống") Long> orderedActivityIds
) {
}
