package com.backend.trip.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.config.SecurityConfig;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtService;
import com.backend.trip.dto.DestinationSummaryDto;
import com.backend.trip.dto.TripDetailResponse;
import com.backend.trip.service.TripService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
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
class TripControllerDetailTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TripService tripService;

    private TripDetailResponse detailDto(Long id) {
        return new TripDetailResponse(
                id,
                42L,
                5L,
                "Đà Nẵng",
                "Đà Nẵng 3N2Đ",
                "Hà Nội",
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2027, 1, 1),
                new BigDecimal("15000000.00"),
                "VND",
                2,
                "Biển",
                "Asia/Ho_Chi_Minh",
                "DRAFT",
                Instant.parse("2026-12-20T10:00:00Z"),
                Instant.parse("2026-12-21T10:00:00Z"),
                3L,
                new DestinationSummaryDto(5L, "Đà Nẵng")
        );
    }

    @Test
    void shouldReturn200WithTripDetailWhenOwner() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.getTripDetail(42L, 100L)).thenReturn(detailDto(100L));

        mockMvc.perform(get("/api/trips/100")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("Đà Nẵng 3N2Đ"))
                .andExpect(jsonPath("$.destinationName").value("Đà Nẵng"))
                .andExpect(jsonPath("$.durationDays").value(3))
                .andExpect(jsonPath("$.destination.id").value(5))
                .andExpect(jsonPath("$.destination.name").value("Đà Nẵng"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void shouldReturn401Err004WithoutToken() throws Exception {
        mockMvc.perform(get("/api/trips/100"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(tripService, never()).getTripDetail(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldReturn403Err003WhenTripBelongsToAnotherUser() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.getTripDetail(42L, 100L))
                .thenThrow(new ForbiddenException("Bạn không có quyền truy cập chuyến đi này"));

        mockMvc.perform(get("/api/trips/100")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.name").doesNotExist())
                .andExpect(jsonPath("$.destinationName").doesNotExist());
    }

    @Test
    void shouldReturn404Err002WhenTripDoesNotExist() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.getTripDetail(42L, 999L))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy chuyến đi"));

        mockMvc.perform(get("/api/trips/999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"));
    }
}
