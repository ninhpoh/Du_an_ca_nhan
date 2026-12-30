package com.backend.destination.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.config.SecurityConfig;
import com.backend.destination.dto.DestinationSearchResponse;
import com.backend.destination.dto.DestinationSummaryDto;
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
class DestinationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DestinationService destinationService;

    private DestinationSearchResponse searchResponse(boolean degraded) {
        return new DestinationSearchResponse(
                List.of(
                        new DestinationSummaryDto(
                                1L,
                                "Đà Nẵng",
                                "Việt Nam",
                                "Duyên hải Nam Trung Bộ",
                                "Thành phố biển miền Trung",
                                "https://example.com/da-nang.jpg",
                                new BigDecimal("16.0544068"),
                                new BigDecimal("108.2021667"),
                                "CURATED"
                        )
                ),
                0,
                12,
                1,
                degraded
        );
    }

    @Test
    void shouldReturn200WithPagedDestinationsWhenAuthenticated() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(destinationService.search("Đà Nẵng", "Việt Nam", 0, 12))
                .thenReturn(searchResponse(false));

        mockMvc.perform(get("/api/destinations")
                        .param("q", "Đà Nẵng")
                        .param("country", "Việt Nam")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Đà Nẵng"))
                .andExpect(jsonPath("$.items[0].country").value("Việt Nam"))
                .andExpect(jsonPath("$.items[0].region").value("Duyên hải Nam Trung Bộ"))
                .andExpect(jsonPath("$.items[0].source").value("CURATED"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.externalDegraded").value(false));
    }

    @Test
    void shouldReturn200WithDefaultsWhenParamsAreOmitted() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(destinationService.search(null, null, 0, 12)).thenReturn(searchResponse(false));

        mockMvc.perform(get("/api/destinations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Đà Nẵng"))
                .andExpect(jsonPath("$.externalDegraded").value(false));
    }

    @Test
    void shouldExposeExternalDegradedFlag() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(destinationService.search("Đà Nẵng", null, 0, 12))
                .thenReturn(searchResponse(true));

        mockMvc.perform(get("/api/destinations")
                        .param("q", "Đà Nẵng")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Đà Nẵng"))
                .andExpect(jsonPath("$.externalDegraded").value(true));
    }

    @Test
    void shouldReturn401Err004WithoutToken() throws Exception {
        mockMvc.perform(get("/api/destinations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(destinationService, never()).search(any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturn400Err001WhenSizeExceedsMax() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(get("/api/destinations")
                        .param("size", "51")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));

        verify(destinationService, never()).search(any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturn400Err001WhenPageIsNegative() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(get("/api/destinations")
                        .param("page", "-1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));

        verify(destinationService, never()).search(any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldReturn400Err001WhenSizeIsZero() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(get("/api/destinations")
                        .param("size", "0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));

        verify(destinationService, never()).search(any(), any(), anyInt(), anyInt());
    }
}
