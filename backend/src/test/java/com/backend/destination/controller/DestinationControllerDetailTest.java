package com.backend.destination.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.config.SecurityConfig;
import com.backend.destination.dto.DestinationDetailDto;
import com.backend.destination.dto.PlaceSummaryDto;
import com.backend.destination.service.DestinationService;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DestinationController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class DestinationControllerDetailTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DestinationService destinationService;

    private DestinationDetailDto detailResponse() {
        return new DestinationDetailDto(
                1L,
                "Đà Nẵng",
                "Việt Nam",
                "Duyên hải Nam Trung Bộ",
                "Thành phố biển miền Trung",
                "https://example.com/da-nang.jpg",
                new BigDecimal("16.0544068"),
                new BigDecimal("108.2021667"),
                List.of(
                        new PlaceSummaryDto(
                                10L,
                                "Bãi biển Mỹ Khê",
                                "BEACH",
                                "Bãi biển cát trắng",
                                "Võ Nguyên Giáp, Đà Nẵng",
                                new BigDecimal("16.0615000"),
                                new BigDecimal("108.2478000"),
                                "24/7",
                                BigDecimal.ZERO,
                                true
                        ),
                        new PlaceSummaryDto(
                                11L,
                                "Chợ đêm",
                                "SHOPPING",
                                "Chợ đêm địa phương",
                                "Hội An",
                                null,
                                null,
                                "17:00-23:00",
                                null,
                                false
                        )
                )
        );
    }

    @Test
    void shouldReturn200WithDestinationDetailWhenAuthenticated() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(destinationService.getDetail(1L)).thenReturn(detailResponse());

        mockMvc.perform(get("/api/destinations/1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Đà Nẵng"))
                .andExpect(jsonPath("$.country").value("Việt Nam"))
                .andExpect(jsonPath("$.region").value("Duyên hải Nam Trung Bộ"))
                .andExpect(jsonPath("$.description").value("Thành phố biển miền Trung"))
                .andExpect(jsonPath("$.imageUrl").value("https://example.com/da-nang.jpg"))
                .andExpect(jsonPath("$.latitude").value(16.0544068))
                .andExpect(jsonPath("$.longitude").value(108.2021667))
                .andExpect(jsonPath("$.places[0].id").value(10))
                .andExpect(jsonPath("$.places[0].name").value("Bãi biển Mỹ Khê"))
                .andExpect(jsonPath("$.places[0].category").value("BEACH"))
                .andExpect(jsonPath("$.places[0].isVerified").value(true))
                .andExpect(jsonPath("$.places[1].id").value(11))
                .andExpect(jsonPath("$.places[1].isVerified").value(false))
                .andExpect(jsonPath("$.places[1].latitude").doesNotExist())
                .andExpect(jsonPath("$.places[1].estimatedCost").doesNotExist());
    }

    @Test
    void shouldReturn404Err002WhenDestinationDoesNotExist() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(destinationService.getDetail(999L))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy điểm đến"));

        mockMvc.perform(get("/api/destinations/999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"))
                .andExpect(jsonPath("$.message").value("Không tìm thấy điểm đến"));
    }

    @Test
    void shouldReturn401Err004WithoutToken() throws Exception {
        mockMvc.perform(get("/api/destinations/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));
    }

    @Test
    void shouldReturn200WithPlacesListForDestination() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(destinationService.getPlacesByDestination(1L)).thenReturn(detailResponse().places());

        mockMvc.perform(get("/api/destinations/1/places")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].isVerified").value(true))
                .andExpect(jsonPath("$[1].id").value(11))
                .andExpect(jsonPath("$[1].isVerified").value(false));
    }

    @Test
    void shouldReturn404Err002WhenGettingPlacesForMissingDestination() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(destinationService.getPlacesByDestination(999L))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy điểm đến"));

        mockMvc.perform(get("/api/destinations/999/places")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"));
    }
}
