package com.backend.trip.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.config.SecurityConfig;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtService;
import com.backend.trip.dto.CreateTripRequest;
import com.backend.trip.dto.TripResponse;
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
class TripControllerCreateTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TripService tripService;

    @Test
    void shouldReturn201CreatedWhenValidRequestWithJwt() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        TripResponse response = new TripResponse(
                100L,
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
        when(tripService.createTrip(eq(42L), any(CreateTripRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/trips")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Đà Nẵng 3N2Đ",
                                  "destinationId": 5,
                                  "origin": "Hà Nội",
                                  "startDate": "2026-12-30",
                                  "endDate": "2027-01-01",
                                  "budget": 15000000,
                                  "currency": "VND",
                                  "numberOfPeople": 2,
                                  "travelStyle": "Ẩm thực, Biển"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.userId").value(42))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.currency").value("VND"));
    }

    @Test
    void shouldReturn401Err004WithoutToken() throws Exception {
        mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Đà Nẵng",
                                  "startDate": "2026-12-30",
                                  "endDate": "2027-01-01",
                                  "budget": 15000000,
                                  "numberOfPeople": 2
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        verify(tripService, never()).createTrip(any(), any());
    }

    @Test
    void shouldReturn400Err001WhenBudgetOrPeopleInvalid() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(post("/api/trips")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Đà Nẵng",
                                  "startDate": "2026-12-30",
                                  "endDate": "2027-01-01",
                                  "budget": 0,
                                  "numberOfPeople": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details", hasSize(2)))
                .andExpect(jsonPath("$.details[*].field", hasItem("budget")))
                .andExpect(jsonPath("$.details[*].field", hasItem("numberOfPeople")));

        verify(tripService, never()).createTrip(any(), any());
    }

    @Test
    void shouldReturn400Err001WhenEndDateBeforeStartDate() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.createTrip(eq(42L), any(CreateTripRequest.class)))
                .thenThrow(new BusinessValidationException(
                        "endDate",
                        "BR-001: Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu"
                ));

        mockMvc.perform(post("/api/trips")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Đà Nẵng",
                                  "startDate": "2026-12-31",
                                  "endDate": "2026-12-30",
                                  "budget": 5000000,
                                  "numberOfPeople": 2
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].field").value("endDate"));
    }

    @Test
    void shouldReturn404Err002WhenDestinationNotFound() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(tripService.createTrip(eq(42L), any(CreateTripRequest.class)))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy điểm đến"));

        mockMvc.perform(post("/api/trips")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Đà Nẵng",
                                  "destinationId": 999,
                                  "startDate": "2026-12-30",
                                  "endDate": "2027-01-01",
                                  "budget": 5000000,
                                  "numberOfPeople": 2
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"));
    }
}

