package com.backend.trip.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateTripRequest(
        @NotBlank(message = "Tên chuyến đi không được để trống")
        @Size(max = 200, message = "Tên chuyến đi không được vượt quá 200 ký tự")
        String name,

        Long destinationId,

        @Size(max = 255, message = "Điểm xuất phát không được vượt quá 255 ký tự")
        String origin,

        @NotNull(message = "Ngày bắt đầu không được để trống")
        LocalDate startDate,

        @NotNull(message = "Ngày kết thúc không được để trống")
        LocalDate endDate,

        @NotNull(message = "Ngân sách không được để trống")
        @DecimalMin(value = "0.01", message = "BR-002: Ngân sách phải lớn hơn 0")
        BigDecimal budget,

        @Size(max = 10, message = "Mã tiền tệ không được vượt quá 10 ký tự")
        String currency,

        @NotNull(message = "Số người không được để trống")
        @Min(value = 1, message = "BR-003: Số người phải lớn hơn hoặc bằng 1")
        Integer numberOfPeople,

        @Size(max = 100, message = "Phong cách du lịch không được vượt quá 100 ký tự")
        String travelStyle,

        @Size(max = 64, message = "Múi giờ không được vượt quá 64 ký tự")
        String timezone
) {
}

