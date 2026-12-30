package com.backend.trip.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.config.SecurityConfig;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtService;
import com.backend.trip.dto.TripUpdateResponse;
import com.backend.trip.dto.UpdateTripRequest;
import com.backend.trip.service.TripService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TripController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class TripControllerUpdateTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TripService tripService;

    private TripUpdateResponse updateDto(Long id) {
        return new TripUpdateResponse(
                id,
                42L,
                5L,
                "Đà Nẵng",
                "Đà Nẵng 4N3Đ",
                "TP.HCM",
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1),
                new BigDecimal("20000000.00"),
                "VND",
                3,
                "Nghỉ dưỡng",
                "Asia/Ho_Chi_Minh",
                "PLANNED",
                Instant.parse("2026-12-20T10:00:00Z"),
                Instant.parse("2026-12-22T10:00:00Z"),
                2L
        );
    }

    @Test
    void shouldReturn200WithUpdatedTripWhenOwner() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.updateTrip(eq(42L), eq(100L), any(UpdateTripRequest.class)))
                .thenReturn(updateDto(100L));

        mockMvc.perform(patch("/api/trips/100")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Đà Nẵng 4N3Đ",
                                  "status": "PLANNED",
                                  "budget": 20000000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("Đà Nẵng 4N3Đ"))
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.activitiesOutsideTripCount").value(2));
    }

    @Test
    void shouldReturn400Err001WhenStatusIsInvalid() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(patch("/api/trips/100")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "INVALID" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));

        verify(tripService, never()).updateTrip(any(), any(), any());
    }

    @Test
    void shouldReturn400Err001WhenBudgetIsInvalid() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(patch("/api/trips/100")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "budget": 0 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));

        verify(tripService, never()).updateTrip(any(), any(), any());
    }

    @Test
    void shouldReturn400Err001WhenEndDateBeforeStartDate() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.updateTrip(eq(42L), eq(100L), any(UpdateTripRequest.class)))
                .thenThrow(new BusinessValidationException(
                        "endDate",
                        "BR-001: Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu"
                ));

        mockMvc.perform(patch("/api/trips/100")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "endDate": "2026-12-01" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("endDate"));
    }

    @Test
    void shouldReturn400Err001WhenTimezoneIsInvalid() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.updateTrip(eq(42L), eq(100L), any(UpdateTripRequest.class)))
                .thenThrow(new BusinessValidationException(
                        "timezone",
                        "BR-013: Múi giờ chuyến đi không hợp lệ"
                ));

        mockMvc.perform(patch("/api/trips/100")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "timezone": "Mars/Olympus" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("timezone"));
    }

    @Test
    void shouldReturn401Err004WithoutToken() throws Exception {
        mockMvc.perform(patch("/api/trips/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "New name" }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(tripService, never()).updateTrip(any(), any(), any());
    }

    @Test
    void shouldReturn403Err003WhenTripBelongsToAnotherUser() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.updateTrip(eq(42L), eq(100L), any(UpdateTripRequest.class)))
                .thenThrow(new ForbiddenException("Bạn không có quyền chỉnh sửa chuyến đi này"));

        mockMvc.perform(patch("/api/trips/100")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "New name" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.name").doesNotExist());
    }

    @Test
    void shouldReturn404Err002WhenTripDoesNotExist() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.updateTrip(eq(42L), eq(999L), any(UpdateTripRequest.class)))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy chuyến đi"));

        mockMvc.perform(patch("/api/trips/999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "New name" }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"));
    }
}
