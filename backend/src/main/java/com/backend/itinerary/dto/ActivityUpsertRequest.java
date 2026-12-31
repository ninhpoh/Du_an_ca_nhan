package com.backend.itinerary.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalTime;

public record ActivityUpsertRequest(
        @NotBlank(message = "Tiêu đề hoạt động không được để trống")
        @Size(max = 200, message = "Tiêu đề hoạt động không được vượt quá 200 ký tự")
        String title,
        @Size(max = 2000, message = "Mô tả không được vượt quá 2000 ký tự")
        String description,
        @Size(max = 255, message = "Địa điểm không được vượt quá 255 ký tự")
        String location,
        Long placeId,
        @NotNull(message = "Giờ bắt đầu không được để trống")
        LocalTime startTime,
        @NotNull(message = "Giờ kết thúc không được để trống")
        LocalTime endTime,
        @DecimalMin(value = "0.00", message = "Chi phí ước tính phải lớn hơn hoặc bằng 0")
        BigDecimal estimatedCost,
        @Size(max = 2000, message = "Ghi chú không được vượt quá 2000 ký tự")
        String notes
) {
}
