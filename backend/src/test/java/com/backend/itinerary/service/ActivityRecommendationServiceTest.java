package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.ai.client.AiItineraryClient;
import com.backend.ai.dto.AiActivitySuggestionContext;
import com.backend.ai.dto.AiActivitySuggestionsPayload;
import com.backend.ai.dto.AiItineraryPayload;
import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.itinerary.dto.ActivitySuggestionDto;
import com.backend.itinerary.dto.SuggestActivitiesRequest;
import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.place.service.PlaceVerificationService;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import com.backend.user.entity.UserPreference;
import com.backend.user.repository.UserPreferenceRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActivityRecommendationServiceTest {

    @Mock
    private TripRepository tripRepository;
    @Mock
    private DestinationRepository destinationRepository;
    @Mock
    private UserPreferenceRepository userPreferenceRepository;
    @Mock
    private ItineraryRepository itineraryRepository;
    @Mock
    private ItineraryDayRepository itineraryDayRepository;
    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private AiItineraryClient aiItineraryClient;
    @Mock
    private PlaceVerificationService placeVerificationService;

    private ActivityRecommendationService service;

    @BeforeEach
    void setUp() {
        service = new ActivityRecommendationService(
                tripRepository,
                destinationRepository,
                userPreferenceRepository,
                itineraryRepository,
                itineraryDayRepository,
                activityRepository,
                aiItineraryClient,
                placeVerificationService
        );
    }

    private Trip sampleTrip() {
        Trip trip = new Trip();
        trip.setId(100L);
        trip.setUserId(42L);
        trip.setDestinationId(5L);
        trip.setName("Đà Nẵng 2N1Đ");
        trip.setStartDate(LocalDate.of(2026, 12, 20));
        trip.setEndDate(LocalDate.of(2026, 12, 21));
        trip.setBudget(new BigDecimal("1000000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setTravelStyle("Khám phá");
        return trip;
    }

    private Itinerary sampleItinerary() {
        Itinerary itinerary = new Itinerary();
        itinerary.setId(500L);
        itinerary.setTripId(100L);
        itinerary.setTotalEstimatedCost(new BigDecimal("600000.00"));
        return itinerary;
    }

    private ItineraryDay sampleDay() {
        ItineraryDay day = new ItineraryDay();
        day.setId(501L);
        day.setItineraryId(500L);
        day.setDayNumber(1);
        day.setDate(LocalDate.of(2026, 12, 20));
        day.setSummary("Trung tâm Đà Nẵng");
        return day;
    }

    private AiItineraryPayload.AiActivity aiActivity(
            String title,
            String location,
            String start,
            String end,
            String cost
    ) {
        return new AiItineraryPayload.AiActivity(
                title,
                "Mô tả " + title,
                location,
                16.0611,
                108.2275,
                LocalTime.parse(start),
                LocalTime.parse(end),
                new BigDecimal(cost),
                null
        );
    }

    private void stubOwnedDay() {
        when(tripRepository.findById(100L)).thenReturn(Optional.of(sampleTrip()));
        Destination destination = new Destination();
        destination.setId(5L);
        destination.setName("Đà Nẵng");
        lenient().when(destinationRepository.findById(5L)).thenReturn(Optional.of(destination));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(sampleItinerary()));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(sampleDay()));
    }

    @Test
    void shouldFallbackToDefaultInterestsAndPreferenceTravelStyleWhenEmpty() {
        Trip trip = sampleTrip();
        trip.setTravelStyle("   ");
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        Destination destination = new Destination();
        destination.setId(5L);
        destination.setName("Đà Nẵng");
        when(destinationRepository.findById(5L)).thenReturn(Optional.of(destination));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(sampleItinerary()));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(sampleDay()));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L)).thenReturn(List.of());

        UserPreference preference = new UserPreference();
        preference.setTravelStyle("Nghỉ dưỡng nhẹ nhàng");
        preference.setInterests("   ");
        when(userPreferenceRepository.findByUser_Id(42L)).thenReturn(Optional.of(preference));

        when(aiItineraryClient.suggestActivities(any())).thenReturn(new AiActivitySuggestionsPayload(List.of(
                aiActivity("Dạo sông Hàn", "Bờ sông Hàn", "16:00", "17:30", "0")
        )));
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(true);

        List<ActivitySuggestionDto> suggestions = service.suggestActivities(
                100L,
                501L,
                42L,
                new SuggestActivitiesRequest("EVENING", "  Ưu tiên thư giãn\u0000  ")
        );

        assertThat(suggestions).hasSize(1);
        ArgumentCaptor<AiActivitySuggestionContext> captor = ArgumentCaptor.forClass(AiActivitySuggestionContext.class);
        verify(aiItineraryClient).suggestActivities(captor.capture());
        AiActivitySuggestionContext ctx = captor.getValue();
        assertThat(ctx.tripContext().travelStyle()).isEqualTo("Nghỉ dưỡng nhẹ nhàng");
        assertThat(ctx.tripContext().interests())
                .containsExactly("tham quan", "ẩm thực địa phương", "văn hóa");
        assertThat(ctx.preferredPeriod()).isEqualTo("EVENING");
        assertThat(ctx.additionalNotes()).isEqualTo("Ưu tiên thư giãn");
        assertThat(ctx.remainingBudget()).isEqualByComparingTo(new BigDecimal("400000.00"));
    }

    @Test
    void shouldReturnVerifiedAndUnverifiedSuggestionsWithIsEstimatedTrueAndNoDbMutation() {
        stubOwnedDay();
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L)).thenReturn(List.of());
        UserPreference preference = new UserPreference();
        preference.setInterests("Ẩm thực, Văn hóa");
        when(userPreferenceRepository.findByUser_Id(42L)).thenReturn(Optional.of(preference));

        when(aiItineraryClient.suggestActivities(any())).thenReturn(new AiActivitySuggestionsPayload(List.of(
                aiActivity("Thăm Bảo tàng Chăm", "Bảo tàng Điêu khắc Chăm", "09:00", "10:30", "120000"),
                aiActivity("Ăn tối nhà hàng sang", "Nhà hàng Ảo", "19:00", "20:30", "500000")
        )));
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(true, false);

        List<ActivitySuggestionDto> results = service.suggestActivities(
                100L,
                501L,
                42L,
                new SuggestActivitiesRequest(null, null)
        );

        assertThat(results).hasSize(2);
        assertThat(results).allSatisfy(item -> assertThat(item.isEstimated()).isTrue());
        assertThat(results.get(0).verified()).isTrue();
        assertThat(results.get(0).exceedsRemainingBudget()).isFalse();
        assertThat(results.get(1).verified()).isFalse();
        // Remaining budget is 1,000,000 - 600,000 = 400,000; 500,000 exceeds it.
        assertThat(results.get(1).exceedsRemainingBudget()).isTrue();

        verify(activityRepository, never()).save(any());
    }

    @Test
    void shouldFlagTimeConflictWhenSuggestionOverlapsExistingActivity() {
        stubOwnedDay();
        Activity existing = new Activity();
        existing.setId(1L);
        existing.setTitle("Bà Nà Hills");
        existing.setStartTime(LocalDateTime.of(2026, 12, 20, 9, 0));
        existing.setEndTime(LocalDateTime.of(2026, 12, 20, 11, 0));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L)).thenReturn(List.of(existing));
        when(userPreferenceRepository.findByUser_Id(42L)).thenReturn(Optional.empty());

        when(aiItineraryClient.suggestActivities(any())).thenReturn(new AiActivitySuggestionsPayload(List.of(
                aiActivity("Hoạt động trùng giờ", "Cầu Rồng", "10:00", "11:30", "50000"),
                aiActivity("Hoạt động trống giờ", "Biển Mỹ Khê", "14:00", "15:30", "0")
        )));
        when(placeVerificationService.verifyPlace(any(), eq("Đà Nẵng"))).thenReturn(true);

        List<ActivitySuggestionDto> results = service.suggestActivities(100L, 501L, 42L, null);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).title()).isEqualTo("Hoạt động trùng giờ");
        assertThat(results.get(0).timeConflict()).isTrue();
        assertThat(results.get(1).title()).isEqualTo("Hoạt động trống giờ");
        assertThat(results.get(1).timeConflict()).isFalse();
    }

    @Test
    void shouldThrowErr006WhenAiReturnsInvalidOrEmptySuggestions() {
        stubOwnedDay();
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L)).thenReturn(List.of());
        when(userPreferenceRepository.findByUser_Id(42L)).thenReturn(Optional.empty());
        when(aiItineraryClient.suggestActivities(any())).thenReturn(new AiActivitySuggestionsPayload(List.of(
                aiActivity("Lỗi giờ", "Đà Nẵng", "14:00", "13:00", "100000")
        )));

        assertThatThrownBy(() -> service.suggestActivities(100L, 501L, 42L, null))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> assertThat(((AiSchemaValidationException) ex).getErrorCode())
                        .isEqualTo("ERR-006"));
    }

    @Test
    void shouldThrowForbiddenErr003WhenUserDoesNotOwnTrip() {
        Trip foreignTrip = sampleTrip();
        foreignTrip.setUserId(99L);
        when(tripRepository.findById(100L)).thenReturn(Optional.of(foreignTrip));

        assertThatThrownBy(() -> service.suggestActivities(100L, 501L, 42L, null))
                .isInstanceOf(ForbiddenException.class);

        verify(aiItineraryClient, never()).suggestActivities(any());
    }

    @Test
    void shouldThrowNotFoundErr002WhenDayDoesNotBelongToTripItinerary() {
        when(tripRepository.findById(100L)).thenReturn(Optional.of(sampleTrip()));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(sampleItinerary()));
        ItineraryDay otherDay = sampleDay();
        otherDay.setItineraryId(999L);
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(otherDay));

        assertThatThrownBy(() -> service.suggestActivities(100L, 501L, 42L, null))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(aiItineraryClient, never()).suggestActivities(any());
    }
}
