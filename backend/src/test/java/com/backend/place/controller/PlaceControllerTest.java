package com.backend.place.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.GeocodingException;
import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.config.SecurityConfig;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PlaceController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class PlaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StadiaGeocodingClient stadiaGeocodingClient;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void shouldRejectUnauthenticatedRequestWith401() throws Exception {
        mockMvc.perform(get("/api/places/search").param("q", "Đà Nẵng"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));
    }

    @Test
    void shouldReturnMappedPlaceDtosWhenAuthenticated() throws Exception {
        when(stadiaGeocodingClient.search("Cầu Rồng")).thenReturn(List.of(
                new PlaceSearchResultDto(
                        "Cầu Rồng",
                        "Cầu Rồng, Hải Châu, Đà Nẵng, Việt Nam",
                        16.0611,
                        108.2275
                )
        ));

        mockMvc.perform(get("/api/places/search").param("q", "Cầu Rồng").with(user("traveler@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Cầu Rồng"))
                .andExpect(jsonPath("$[0].address").value("Cầu Rồng, Hải Châu, Đà Nẵng, Việt Nam"))
                .andExpect(jsonPath("$[0].lat").value(16.0611))
                .andExpect(jsonPath("$[0].lng").value(108.2275))
                .andExpect(jsonPath("$[0].features").doesNotExist())
                .andExpect(jsonPath("$[0].geometry").doesNotExist());
    }

    @Test
    void shouldReturnValidationErrorWhenQueryIsBlank() throws Exception {
        mockMvc.perform(get("/api/places/search").param("q", "   ").with(user("traveler@example.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"));
    }

    @Test
    void shouldReturnUnifiedErrorWhenStadiaReturns429() throws Exception {
        when(stadiaGeocodingClient.search("Đà Nẵng")).thenThrow(
                new GeocodingException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Dịch vụ bản đồ đang quá tải, vui lòng thử lại sau"
                )
        );

        mockMvc.perform(get("/api/places/search").param("q", "Đà Nẵng").with(user("traveler@example.com")))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("ERR-007"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturnUnifiedErrorWhenStadiaTimesOut() throws Exception {
        when(stadiaGeocodingClient.search("Hội An")).thenThrow(
                new GeocodingException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Không thể kết nối tới dịch vụ bản đồ, vui lòng thử lại sau"
                )
        );

        mockMvc.perform(get("/api/places/search").param("q", "Hội An").with(user("traveler@example.com")))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.code").value("ERR-007"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }
}
