package com.backend.itinerary.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.AiServiceException;
import com.backend.common.exception.ApiErrorResponse;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.common.exception.ScheduleConflictException;
import com.backend.config.SecurityConfig;
import com.backend.itinerary.dto.ActivitySuggestionDto;
import com.backend.itinerary.dto.ActivityUpsertRequest;
import com.backend.itinerary.dto.ConfirmItineraryRequest;
import com.backend.itinerary.dto.GenerateItineraryRequest;
import com.backend.itinerary.dto.ItineraryPreviewDto;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.dto.ReorderActivitiesRequest;
import com.backend.itinerary.dto.SuggestActivitiesRequest;
import com.backend.itinerary.service.ActivityRecommendationService;
import com.backend.itinerary.service.ItineraryGenerationService;
import com.backend.itinerary.service.ItineraryQueryService;
import com.backend.itinerary.service.ManualActivityService;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ItineraryController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class ItineraryControllerTest {

    private static final String VALID_CONFIRM_JSON = """
            {
              "itinerary": {
                "days": [
                  {
                    "dayNumber": 1,
                    "date": "2026-12-20",
                    "summary": "Trung tâm Đà Nẵng",
                    "activities": [
                      {
                        "title": "Ăn sáng mì Quảng",
                        "description": "Món địa phương",
                        "location": "Quán Mì Quảng Bà Mua",
                        "latitude": 16.0678,
                        "longitude": 108.2208,
                        "startTime": "08:00:00",
                        "endTime": "09:00:00",
                        "estimatedCost": 120000,
                        "notes": null
                      }
                    ]
                  }
                ]
              }
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ItineraryGenerationService itineraryGenerationService;

    @MockitoBean
    private ItineraryQueryService itineraryQueryService;

    @MockitoBean
    private ManualActivityService manualActivityService;

    @MockitoBean
    private ActivityRecommendationService activityRecommendationService;

    private ItineraryPreviewDto previewDto() {
        return new ItineraryPreviewDto(
                100L,
                new BigDecimal("800000.00"),
                "VND",
                true,
                false,
                true,
                List.of(new ItineraryPreviewDto.PreviewDay(
                        1,
                        LocalDate.of(2026, 12, 20),
                        "Trung tâm Đà Nẵng",
                        List.of(new ItineraryPreviewDto.PreviewActivity(
                                "Ăn sáng mì Quảng",
                                "Món địa phương",
                                "Quán Mì Quảng Bà Mua",
                                16.0678,
                                108.2208,
                                LocalTime.of(8, 0),
                                LocalTime.of(9, 0),
                                new BigDecimal("120000.00"),
                                null,
                                true
                        ))
                ))
        );
    }

    private ItineraryResponseDto responseDto() {
        return new ItineraryResponseDto(
                500L,
                100L,
                1,
                "ACTIVE",
                new BigDecimal("800000.00"),
                "VND",
                List.of(new ItineraryResponseDto.DayResponse(
                        501L,
                        1,
                        LocalDate.of(2026, 12, 20),
                        "Trung tâm Đà Nẵng",
                        List.of(new ItineraryResponseDto.ActivityResponse(
                                601L,
                                "Ăn sáng mì Quảng",
                                "Món địa phương",
                                LocalTime.of(8, 0),
                                LocalTime.of(9, 0),
                                new BigDecimal("120000.00"),
                                "Địa điểm: Quán Mì Quảng Bà Mua",
                                "PLANNED",
                                88L,
                                true
                        ))
                ))
        );
    }

    @Test
    void shouldReturn200WithPreviewWhenOwnerRequestIsValid() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.generatePreview(eq(100L), eq(42L), any(GenerateItineraryRequest.class)))
                .thenReturn(previewDto());

        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "hardBudget": true, "additionalNotes": "Ưu tiên quán ăn địa phương" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(100))
                .andExpect(jsonPath("$.totalEstimatedCost").value(800000.00))
                .andExpect(jsonPath("$.currency").value("VND"))
                .andExpect(jsonPath("$.isEstimated").value(true))
                .andExpect(jsonPath("$.budgetExceeded").value(false))
                .andExpect(jsonPath("$.hardBudget").value(true))
                .andExpect(jsonPath("$.days", hasSize(1)))
                .andExpect(jsonPath("$.days[0].activities[0].title").value("Ăn sáng mì Quảng"))
                .andExpect(jsonPath("$.days[0].activities[0].verified").value(true));
    }

    @Test
    void shouldReturn200WithPersistedItineraryWhenConfirming() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.confirmGeneratedItinerary(eq(100L), eq(42L), any(ConfirmItineraryRequest.class)))
                .thenReturn(responseDto());

        mockMvc.perform(post("/api/trips/100/itinerary/confirm")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "itinerary": {
                                    "days": [
                                      {
                                        "dayNumber": 1,
                                        "date": "2026-12-20",
                                        "summary": "Trung tâm Đà Nẵng",
                                        "activities": [
                                          {
                                            "title": "Ăn sáng mì Quảng",
                                            "description": "Món địa phương",
                                            "location": "Quán Mì Quảng Bà Mua",
                                            "latitude": 16.0678,
                                            "longitude": 108.2208,
                                            "startTime": "08:00:00",
                                            "endTime": "09:00:00",
                                            "estimatedCost": 120000,
                                            "notes": null
                                          }
                                        ]
                                      }
                                    ]
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itineraryId").value(500))
                .andExpect(jsonPath("$.tripId").value(100))
                .andExpect(jsonPath("$.versionNumber").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalEstimatedCost").value(800000.00))
                .andExpect(jsonPath("$.days[0].activities[0].title").value("Ăn sáng mì Quảng"))
                .andExpect(jsonPath("$.days[0].activities[0].placeId").value(88))
                .andExpect(jsonPath("$.days[0].activities[0].isVerified").value(true));
    }

    @Test
    void shouldReturn401Err004WithoutToken() throws Exception {
        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(itineraryGenerationService, never()).generatePreview(any(), any(), any());
    }

    @Test
    void shouldReturn403Err003WhenCallerDoesNotOwnTrip() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.generatePreview(eq(100L), eq(42L), any(GenerateItineraryRequest.class)))
                .thenThrow(new ForbiddenException("Bạn không có quyền tạo lịch trình cho chuyến đi này"));

        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.days").doesNotExist());
    }

    @Test
    void shouldReturn404Err002WhenTripDoesNotExist() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.generatePreview(eq(999L), eq(42L), any(GenerateItineraryRequest.class)))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy chuyến đi"));

        mockMvc.perform(post("/api/trips/999/itinerary/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"));
    }

    @Test
    void shouldReturn503Err005WhenAiServiceIsUnavailable() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.generatePreview(eq(100L), eq(42L), any(GenerateItineraryRequest.class)))
                .thenThrow(new AiServiceException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "ERR-005",
                        "Dịch vụ AI tạm thời không khả dụng, vui lòng thử lại sau"
                ));

        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ERR-005"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn504Err005WhenAiServiceTimesOut() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.generatePreview(eq(100L), eq(42L), any(GenerateItineraryRequest.class)))
                .thenThrow(new AiServiceException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "ERR-005",
                        "Dịch vụ AI không phản hồi, vui lòng thử lại sau"
                ));

        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.code").value("ERR-005"));
    }

    @Test
    void shouldReturn502Err006WhenAiPayloadFailsSchemaValidation() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.generatePreview(eq(100L), eq(42L), any(GenerateItineraryRequest.class)))
                .thenThrow(new AiSchemaValidationException(
                        "AI trả dữ liệu sai cấu trúc",
                        List.of(new ApiErrorResponse.FieldIssue("days", "Danh sách ngày không được để trống"))
                ));

        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("ERR-006"))
                .andExpect(jsonPath("$.details[0].field").value("days"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn400Err001WhenAdditionalNotesTooLong() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        String longNotes = "a".repeat(1001);

        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"additionalNotes\":\"" + longNotes + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("additionalNotes"));

        verify(itineraryGenerationService, never()).generatePreview(any(), any(), any());
    }

    @Test
    void shouldReturn200WhenGenerateRequestBodyIsOmitted() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.generatePreview(eq(100L), eq(42L), isNull()))
                .thenReturn(previewDto());

        mockMvc.perform(post("/api/trips/100/itinerary/generate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(100))
                .andExpect(jsonPath("$.hardBudget").value(true));

        verify(itineraryGenerationService).generatePreview(eq(100L), eq(42L), isNull());
    }

    @Test
    void shouldReturn401Err004WhenConfirmingWithoutToken() throws Exception {
        mockMvc.perform(post("/api/trips/100/itinerary/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(itineraryGenerationService, never()).confirmGeneratedItinerary(any(), any(), any());
    }

    @Test
    void shouldReturn403Err003WhenNonOwnerConfirmsItinerary() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.confirmGeneratedItinerary(eq(100L), eq(42L), any(ConfirmItineraryRequest.class)))
                .thenThrow(new ForbiddenException("Bạn không có quyền tạo lịch trình cho chuyến đi này"));

        mockMvc.perform(post("/api/trips/100/itinerary/confirm")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CONFIRM_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.itineraryId").doesNotExist());
    }

    @Test
    void shouldReturn400Err001WhenConfirmItineraryIsNull() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(post("/api/trips/100/itinerary/confirm")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("itinerary"));

        verify(itineraryGenerationService, never()).confirmGeneratedItinerary(any(), any(), any());
    }

    @Test
    void shouldReturn502Err006WhenConfirmPayloadFailsSchemaValidation() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryGenerationService.confirmGeneratedItinerary(eq(100L), eq(42L), any(ConfirmItineraryRequest.class)))
                .thenThrow(new AiSchemaValidationException(
                        "AI trả dữ liệu sai cấu trúc",
                        List.of(new ApiErrorResponse.FieldIssue("days", "Danh sách ngày không được để trống"))
                ));

        mockMvc.perform(post("/api/trips/100/itinerary/confirm")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CONFIRM_JSON))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("ERR-006"))
                .andExpect(jsonPath("$.details[0].field").value("days"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn200WithActivitySuggestionsWhenOwnerRequests() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(activityRecommendationService.suggestActivities(
                eq(100L),
                eq(501L),
                eq(42L),
                any(SuggestActivitiesRequest.class)
        )).thenReturn(List.of(
                new ActivitySuggestionDto(
                        "Uống cà phê Sơn Trà",
                        "Ngắm vịnh Đà Nẵng",
                        "Sơn Trà Marina",
                        16.1051,
                        108.2572,
                        LocalTime.of(15, 0),
                        LocalTime.of(16, 30),
                        new BigDecimal("90000.00"),
                        true,
                        true,
                        false,
                        false,
                        "Ước tính cho 2 người"
                )
        ));

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/suggest-activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "period": "AFTERNOON", "notes": "View biển" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Uống cà phê Sơn Trà"))
                .andExpect(jsonPath("$[0].estimatedCost").value(90000.00))
                .andExpect(jsonPath("$[0].isEstimated").value(true))
                .andExpect(jsonPath("$[0].verified").value(true))
                .andExpect(jsonPath("$[0].timeConflict").value(false))
                .andExpect(jsonPath("$[0].exceedsRemainingBudget").value(false));
    }

    @Test
    void shouldReturn401Err004WhenSuggestingActivitiesWithoutToken() throws Exception {
        mockMvc.perform(post("/api/trips/100/itinerary/days/501/suggest-activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(activityRecommendationService, never()).suggestActivities(any(), any(), any(), any());
    }

    @Test
    void shouldReturn403Err003WhenNonOwnerRequestsActivitySuggestions() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(activityRecommendationService.suggestActivities(eq(100L), eq(501L), eq(42L), isNull()))
                .thenThrow(new ForbiddenException("Bạn không có quyền gợi ý hoạt động cho chuyến đi này"));

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/suggest-activities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"));
    }

    @Test
    void shouldReturn400Err001WhenSuggestPeriodIsInvalid() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/suggest-activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "period": "MIDNIGHT" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("period"));

        verify(activityRecommendationService, never()).suggestActivities(any(), any(), any(), any());
    }

    @Test
    void shouldReturn503Err005WhenAiUnavailableForSuggestions() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(activityRecommendationService.suggestActivities(eq(100L), eq(501L), eq(42L), isNull()))
                .thenThrow(new AiServiceException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "ERR-005",
                        "Dịch vụ AI tạm thời không khả dụng"
                ));

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/suggest-activities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ERR-005"));
    }

    @Test
    void shouldReturn200WithDailyItineraryWhenOwnerRequests() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        ItineraryResponseDto dto = new ItineraryResponseDto(
                500L,
                100L,
                true,
                2,
                2,
                "ACTIVE",
                new BigDecimal("800000.00"),
                new BigDecimal("500000.00"),
                "VND",
                true,
                true,
                "Asia/Ho_Chi_Minh",
                List.of(new ItineraryResponseDto.DayResponse(
                        501L,
                        1,
                        LocalDate.of(2026, 12, 20),
                        "Trung tâm Đà Nẵng",
                        List.of(new ItineraryResponseDto.ActivityResponse(
                                601L,
                                "Ăn sáng mì Quảng",
                                "Món địa phương",
                                "19 Trần Bình Trọng, Đà Nẵng",
                                16.0678,
                                108.2208,
                                LocalTime.of(8, 0),
                                LocalTime.of(9, 0),
                                new BigDecimal("120000.00"),
                                true,
                                "Địa điểm: Quán Mì Quảng Bà Mua",
                                "PLANNED",
                                88L,
                                true
                        ))
                ))
        );
        when(itineraryQueryService.getItinerary(100L, 42L)).thenReturn(dto);

        mockMvc.perform(get("/api/trips/100/itinerary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itineraryId").value(500))
                .andExpect(jsonPath("$.tripId").value(100))
                .andExpect(jsonPath("$.hasItinerary").value(true))
                .andExpect(jsonPath("$.currentVersion").value(2))
                .andExpect(jsonPath("$.versionNumber").value(2))
                .andExpect(jsonPath("$.totalEstimatedCost").value(800000.00))
                .andExpect(jsonPath("$.budget").value(500000.00))
                .andExpect(jsonPath("$.currency").value("VND"))
                .andExpect(jsonPath("$.budgetExceeded").value(true))
                .andExpect(jsonPath("$.isEstimated").value(true))
                .andExpect(jsonPath("$.timezone").value("Asia/Ho_Chi_Minh"))
                .andExpect(jsonPath("$.days", hasSize(1)))
                .andExpect(jsonPath("$.days[0].dayNumber").value(1))
                .andExpect(jsonPath("$.days[0].activities[0].title").value("Ăn sáng mì Quảng"))
                .andExpect(jsonPath("$.days[0].activities[0].location").value("19 Trần Bình Trọng, Đà Nẵng"))
                .andExpect(jsonPath("$.days[0].activities[0].latitude").value(16.0678))
                .andExpect(jsonPath("$.days[0].activities[0].longitude").value(108.2208))
                .andExpect(jsonPath("$.days[0].activities[0].isEstimated").value(true))
                .andExpect(jsonPath("$.days[0].activities[0].placeId").value(88))
                .andExpect(jsonPath("$.days[0].activities[0].isVerified").value(true));
    }

    @Test
    void shouldReturn200WithEmptyDaysWhenTripHasNoItinerary() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        ItineraryResponseDto emptyDto = new ItineraryResponseDto(
                null,
                100L,
                false,
                null,
                null,
                null,
                new BigDecimal("0.00"),
                new BigDecimal("500000.00"),
                "VND",
                false,
                true,
                "Asia/Ho_Chi_Minh",
                List.of()
        );
        when(itineraryQueryService.getItinerary(100L, 42L)).thenReturn(emptyDto);

        mockMvc.perform(get("/api/trips/100/itinerary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripId").value(100))
                .andExpect(jsonPath("$.hasItinerary").value(false))
                .andExpect(jsonPath("$.totalEstimatedCost").value(0.0))
                .andExpect(jsonPath("$.days", hasSize(0)));
    }

    @Test
    void shouldReturn401Err004WhenGettingItineraryWithoutToken() throws Exception {
        mockMvc.perform(get("/api/trips/100/itinerary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(itineraryQueryService, never()).getItinerary(any(), any());
    }

    @Test
    void shouldReturn403Err003WhenNonOwnerGetsItinerary() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryQueryService.getItinerary(100L, 42L))
                .thenThrow(new ForbiddenException("Bạn không có quyền xem lịch trình của chuyến đi này"));

        mockMvc.perform(get("/api/trips/100/itinerary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.days").doesNotExist());
    }

    @Test
    void shouldReturn404Err002WhenGettingItineraryForMissingTrip() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(itineraryQueryService.getItinerary(999L, 42L))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy chuyến đi"));

        mockMvc.perform(get("/api/trips/999/itinerary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"));
    }

    @Test
    void shouldReturn201WhenAddingActivity() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(manualActivityService.addActivity(
                eq(100L), eq(501L), eq(42L), any(ActivityUpsertRequest.class)
        )).thenReturn(responseDto());

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Ăn sáng mì Quảng",
                                  "location": "Quán Mì Quảng Bà Mua",
                                  "startTime": "08:00:00",
                                  "endTime": "09:00:00",
                                  "estimatedCost": 120000
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itineraryId").value(500))
                .andExpect(jsonPath("$.days[0].activities[0].title").value("Ăn sáng mì Quảng"));
    }

    @Test
    void shouldReturn400Err001WhenAddingActivityWithBlankTitle() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "   ",
                                  "startTime": "08:00:00",
                                  "endTime": "09:00:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("title"));

        verify(manualActivityService, never()).addActivity(any(), any(), any(), any());
    }

    @Test
    void shouldReturn409Err009WhenAddingOverlappingActivity() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(manualActivityService.addActivity(
                eq(100L), eq(501L), eq(42L), any(ActivityUpsertRequest.class)
        )).thenThrow(new ScheduleConflictException("startTime", "BR-006: Thời gian hoạt động bị trùng lặp"));

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Trùng giờ",
                                  "startTime": "08:30:00",
                                  "endTime": "09:30:00"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR-009"));
    }

    @Test
    void shouldReturn401Err004WhenAddingActivityWithoutToken() throws Exception {
        mockMvc.perform(post("/api/trips/100/itinerary/days/501/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"));

        verify(manualActivityService, never()).addActivity(any(), any(), any(), any());
    }

    @Test
    void shouldReturn403Err003WhenNonOwnerAddsActivity() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(manualActivityService.addActivity(
                eq(100L), eq(501L), eq(42L), any(ActivityUpsertRequest.class)
        )).thenThrow(new ForbiddenException("Bạn không có quyền chỉnh sửa lịch trình"));

        mockMvc.perform(post("/api/trips/100/itinerary/days/501/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Hoạt động",
                                  "startTime": "08:00:00",
                                  "endTime": "09:00:00"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"));
    }

    @Test
    void shouldReturn200WhenUpdatingActivity() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(manualActivityService.updateActivity(
                eq(100L), eq(601L), eq(42L), any(ActivityUpsertRequest.class)
        )).thenReturn(responseDto());

        mockMvc.perform(put("/api/trips/100/itinerary/activities/601")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Ăn sáng mới",
                                  "startTime": "08:15:00",
                                  "endTime": "09:15:00",
                                  "estimatedCost": 130000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itineraryId").value(500));
    }

    @Test
    void shouldReturn409Err009WhenUpdatingActivityCausesConflict() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(manualActivityService.updateActivity(
                eq(100L), eq(601L), eq(42L), any(ActivityUpsertRequest.class)
        )).thenThrow(new ScheduleConflictException("startTime", "BR-006: Trùng giờ"));

        mockMvc.perform(put("/api/trips/100/itinerary/activities/601")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Trùng giờ",
                                  "startTime": "10:00:00",
                                  "endTime": "11:00:00"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR-009"));
    }

    @Test
    void shouldReturn200WhenDeletingActivity() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(manualActivityService.deleteActivity(100L, 601L, 42L)).thenReturn(responseDto());

        mockMvc.perform(delete("/api/trips/100/itinerary/activities/601")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itineraryId").value(500));
    }

    @Test
    void shouldReturn200WhenReorderingActivities() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");
        when(manualActivityService.reorderActivities(
                eq(100L), eq(501L), eq(42L), any(ReorderActivitiesRequest.class)
        )).thenReturn(responseDto());

        mockMvc.perform(patch("/api/trips/100/itinerary/days/501/activities/reorder")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "orderedActivityIds": [602, 601] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itineraryId").value(500));
    }

    @Test
    void shouldReturn400Err001WhenReorderingWithEmptyList() throws Exception {
        String token = jwtService.generateAccessToken(42L, "traveler@example.com");

        mockMvc.perform(patch("/api/trips/100/itinerary/days/501/activities/reorder")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "orderedActivityIds": [] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details[0].field").value("orderedActivityIds"));

        verify(manualActivityService, never()).reorderActivities(any(), any(), any(), any());
    }
}
