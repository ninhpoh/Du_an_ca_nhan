package com.backend.trip.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateTripRequest(
        @Size(min = 1, max = 200, message = "Tên chuyến đi phải từ 1 đến 200 ký tự")
        String name,

        Long destinationId,

        @Size(max = 255, message = "Điểm xuất phát không được vượt quá 255 ký tự")
        String origin,

        LocalDate startDate,

        LocalDate endDate,

        @DecimalMin(value = "0.01", message = "BR-002: Ngân sách phải lớn hơn 0")
        BigDecimal budget,

        @Size(max = 10, message = "Mã tiền tệ không được vượt quá 10 ký tự")
        String currency,

        @Min(value = 1, message = "BR-003: Số người phải lớn hơn hoặc bằng 1")
        Integer numberOfPeople,

        @Size(max = 100, message = "Phong cách du lịch không được vượt quá 100 ký tự")
        String travelStyle,

        @Pattern(
                regexp = "DRAFT|PLANNED|COMPLETED|CANCELLED",
                message = "Trạng thái chuyến đi không hợp lệ"
        )
        String status,

        @Size(max = 64, message = "Múi giờ không được vượt quá 64 ký tự")
        String timezone
) {
}
