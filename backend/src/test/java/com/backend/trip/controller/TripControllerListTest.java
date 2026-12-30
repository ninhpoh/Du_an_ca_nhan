package com.backend.trip.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.config.SecurityConfig;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtService;
import com.backend.trip.dto.TripPageResponse;
import com.backend.trip.dto.TripResponse;
import com.backend.trip.service.TripService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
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
class TripControllerListTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TripService tripService;

    private TripResponse tripDto(Long id) {
        return new TripResponse(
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
                "Ẩm thực, Biển",
                "Asia/Ho_Chi_Minh",
                "DRAFT",
                Instant.now(),
                Instant.now()
        );
    }

    @Test
    void shouldReturn200WithTripPageWhenAuthenticated() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        TripPageResponse page = new TripPageResponse(List.of(tripDto(100L)), 0, 12, 1, 1);
        when(tripService.listTrips(eq(42L), isNull(), eq(0), eq(12))).thenReturn(page);

        mockMvc.perform(get("/api/trips")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(100))
                .andExpect(jsonPath("$.items[0].destinationName").value("Đà Nẵng"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void shouldPassStatusPageAndSizeToService() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        TripPageResponse page = new TripPageResponse(List.of(), 1, 5, 0, 0);
        when(tripService.listTrips(eq(42L), eq("PLANNED"), eq(1), eq(5))).thenReturn(page);

        mockMvc.perform(get("/api/trips")
                        .param("status", "PLANNED")
                        .param("page", "1")
                        .param("size", "5")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    void shouldReturn401Err004WithoutToken() throws Exception {
        mockMvc.perform(get("/api/trips"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        verify(tripService, never()).listTrips(any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturn400Err001WhenSizeAboveMax() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(get("/api/trips")
                        .param("size", "51")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));

        verify(tripService, never()).listTrips(any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturn400Err001WhenPageNegative() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(get("/api/trips")
                        .param("page", "-1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));

        verify(tripService, never()).listTrips(any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturn400Err001WhenServiceRejectsInvalidStatus() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.listTrips(eq(42L), eq("INVALID"), eq(0), eq(12)))
                .thenThrow(new BusinessValidationException("status", "Trạng thái chuyến đi không hợp lệ"));

        mockMvc.perform(get("/api/trips")
                        .param("status", "INVALID")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("status"));
    }
}
