package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.place.entity.Place;
import com.backend.place.repository.PlaceRepository;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ItineraryQueryServiceTest {

    @Mock
    private TripRepository tripRepository;
    @Mock
    private ItineraryRepository itineraryRepository;
    @Mock
    private ItineraryDayRepository itineraryDayRepository;
    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private PlaceRepository placeRepository;

    private ItineraryQueryService service;

    @BeforeEach
    void setUp() {
        service = new ItineraryQueryService(
                tripRepository,
                itineraryRepository,
                itineraryDayRepository,
                activityRepository,
                placeRepository
        );
    }

    private Trip sampleTrip(Long id, Long userId, BigDecimal budget) {
        Trip trip = new Trip();
        trip.setId(id);
        trip.setUserId(userId);
        trip.setName("Đà Nẵng 2N1Đ");
        trip.setStartDate(LocalDate.of(2026, 12, 20));
        trip.setEndDate(LocalDate.of(2026, 12, 21));
        trip.setBudget(budget);
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setStatus("PLANNED");
        return trip;
    }

    private Itinerary sampleItinerary(Long id, Long tripId, int version, BigDecimal storedTotal) {
        Itinerary itinerary = new Itinerary();
        itinerary.setId(id);
        itinerary.setTripId(tripId);
        itinerary.setCurrentVersion(version);
        itinerary.setStatus("ACTIVE");
        itinerary.setTotalEstimatedCost(storedTotal);
        return itinerary;
    }

    private ItineraryDay sampleDay(Long id, Long itineraryId, int dayNumber, LocalDate date, String summary) {
        ItineraryDay day = new ItineraryDay();
        day.setId(id);
        day.setItineraryId(itineraryId);
        day.setDayNumber(dayNumber);
        day.setDate(date);
        day.setSummary(summary);
        return day;
    }

    private Activity sampleActivity(
            Long id,
            Long dayId,
            Long placeId,
            String title,
            LocalDateTime start,
            LocalDateTime end,
            BigDecimal cost,
            String notes
    ) {
        Activity activity = new Activity();
        activity.setId(id);
        activity.setItineraryDayId(dayId);
        activity.setPlaceId(placeId);
        activity.setTitle(title);
        activity.setDescription("Mô tả " + title);
        activity.setStartTime(start);
        activity.setEndTime(end);
        activity.setEstimatedCost(cost);
        activity.setNotes(notes);
        activity.setStatus("PLANNED");
        return activity;
    }

    private Place samplePlace(
            Long id,
            String name,
            String address,
            BigDecimal lat,
            BigDecimal lng,
            boolean isVerified
    ) {
        Place place = new Place();
        place.setId(id);
        place.setDestinationId(5L);
        place.setName(name);
        place.setAddress(address);
        place.setLatitude(lat);
        place.setLongitude(lng);
        place.setIsVerified(isVerified);
        return place;
    }

    @Test
    void shouldReturnSortedDaysActivitiesComputedCostBudgetExceededAndPlaceMetadata() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 2, new BigDecimal("100.00"));

        ItineraryDay day2 = sampleDay(502L, 500L, 2, LocalDate.of(2026, 12, 21), "Biển Mỹ Khê");
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20), "Trung tâm");

        Activity actA = sampleActivity(
                601L, 501L, 11L, "Ăn sáng mì Quảng",
                LocalDateTime.of(2026, 12, 20, 8, 0),
                LocalDateTime.of(2026, 12, 20, 9, 0),
                new BigDecimal("200000"),
                "Địa điểm: Ghi chú cũ"
        );
        Activity actB = sampleActivity(
                602L, 501L, 12L, "Cà phê thử",
                LocalDateTime.of(2026, 12, 20, 14, 0),
                LocalDateTime.of(2026, 12, 20, 16, 0),
                new BigDecimal("150000"),
                null
        );
        Activity actC = sampleActivity(
                603L, 502L, null, "Dạo biển",
                LocalDateTime.of(2026, 12, 21, 9, 0),
                LocalDateTime.of(2026, 12, 21, 11, 0),
                new BigDecimal("250000"),
                "Địa điểm: Bãi biển Mỹ Khê | Mang đồ bơi"
        );
        Activity actD = sampleActivity(
                604L, 502L, null, "Tự do dạo phố",
                LocalDateTime.of(2026, 12, 21, 17, 0),
                LocalDateTime.of(2026, 12, 21, 18, 0),
                null,
                "Tự do dạo phố"
        );

        Place placeVerified = samplePlace(
                11L, "Quán Bà Mua", "19 Trần Bình Trọng, Đà Nẵng",
                new BigDecimal("16.0678000"), new BigDecimal("108.2208000"), true
        );
        Place placeUnverified = samplePlace(
                12L, "Quán Ảo", null, null, null, false
        );

        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(500L))
                .thenReturn(List.of(day2, day1));
        when(activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(List.of(501L, 502L)))
                .thenReturn(List.of(actB, actA, actD, actC));
        when(placeRepository.findAllById(Set.of(11L, 12L)))
                .thenReturn(List.of(placeVerified, placeUnverified));

        ItineraryResponseDto result = service.getItinerary(100L, 42L);

        assertThat(result.itineraryId()).isEqualTo(500L);
        assertThat(result.tripId()).isEqualTo(100L);
        assertThat(result.hasItinerary()).isTrue();
        assertThat(result.currentVersion()).isEqualTo(2);
        assertThat(result.versionNumber()).isEqualTo(2);
        assertThat(result.status()).isEqualTo("ACTIVE");
        assertThat(result.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("600000.00"));
        assertThat(result.budget()).isEqualByComparingTo(new BigDecimal("500000.00"));
        assertThat(result.currency()).isEqualTo("VND");
        assertThat(result.budgetExceeded()).isTrue();
        assertThat(result.isEstimated()).isTrue();
        assertThat(result.timezone()).isEqualTo("Asia/Ho_Chi_Minh");

        assertThat(result.days()).extracting(ItineraryResponseDto.DayResponse::dayNumber)
                .containsExactly(1, 2);

        List<ItineraryResponseDto.ActivityResponse> day1Activities = result.days().get(0).activities();
        assertThat(day1Activities).extracting(ItineraryResponseDto.ActivityResponse::startTime)
                .containsExactly(LocalTime.of(8, 0), LocalTime.of(14, 0));
        assertThat(day1Activities.get(0).location()).isEqualTo("19 Trần Bình Trọng, Đà Nẵng");
        assertThat(day1Activities.get(0).latitude()).isEqualTo(16.0678);
        assertThat(day1Activities.get(0).longitude()).isEqualTo(108.2208);
        assertThat(day1Activities.get(0).isVerified()).isTrue();
        assertThat(day1Activities.get(0).isEstimated()).isTrue();
        assertThat(day1Activities.get(1).location()).isEqualTo("Quán Ảo");
        assertThat(day1Activities.get(1).latitude()).isNull();
        assertThat(day1Activities.get(1).longitude()).isNull();
        assertThat(day1Activities.get(1).isVerified()).isFalse();
        assertThat(day1Activities.get(1).isEstimated()).isTrue();

        List<ItineraryResponseDto.ActivityResponse> day2Activities = result.days().get(1).activities();
        assertThat(day2Activities).extracting(ItineraryResponseDto.ActivityResponse::startTime)
                .containsExactly(LocalTime.of(9, 0), LocalTime.of(17, 0));
        assertThat(day2Activities.get(0).location()).isEqualTo("Bãi biển Mỹ Khê");
        assertThat(day2Activities.get(0).isVerified()).isFalse();
        assertThat(day2Activities.get(0).estimatedCost()).isEqualByComparingTo(new BigDecimal("250000.00"));
        assertThat(day2Activities.get(1).location()).isNull();
        assertThat(day2Activities.get(1).estimatedCost()).isEqualByComparingTo(new BigDecimal("0.00"));

        verify(activityRepository, times(1))
                .findByItineraryDayIdInOrderByStartTimeAscIdAsc(List.of(501L, 502L));
        verify(placeRepository, times(1)).findAllById(Set.of(11L, 12L));
    }

    @Test
    void shouldReturnBudgetExceededFalseWhenTotalCostEqualsBudget() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1, BigDecimal.ZERO);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20), "Ngày 1");
        Activity act = sampleActivity(
                601L, 501L, null, "Hoạt động",
                LocalDateTime.of(2026, 12, 20, 9, 0),
                LocalDateTime.of(2026, 12, 20, 11, 0),
                new BigDecimal("500000.00"),
                null
        );

        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(500L))
                .thenReturn(List.of(day1));
        when(activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(List.of(501L)))
                .thenReturn(List.of(act));

        ItineraryResponseDto result = service.getItinerary(100L, 42L);

        assertThat(result.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("500000.00"));
        assertThat(result.budgetExceeded()).isFalse();
        verify(placeRepository, never()).findAllById(any());
    }

    @Test
    void shouldReturnEmptyItineraryStateWhenTripHasNoItinerary() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.empty());

        ItineraryResponseDto result = service.getItinerary(100L, 42L);

        assertThat(result.hasItinerary()).isFalse();
        assertThat(result.itineraryId()).isNull();
        assertThat(result.tripId()).isEqualTo(100L);
        assertThat(result.currentVersion()).isNull();
        assertThat(result.versionNumber()).isNull();
        assertThat(result.status()).isNull();
        assertThat(result.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("0.00"));
        assertThat(result.budget()).isEqualByComparingTo(new BigDecimal("500000.00"));
        assertThat(result.currency()).isEqualTo("VND");
        assertThat(result.budgetExceeded()).isFalse();
        assertThat(result.isEstimated()).isTrue();
        assertThat(result.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(result.days()).isEmpty();

        verify(itineraryDayRepository, never()).findByItineraryIdOrderByDayNumberAsc(any());
        verify(activityRepository, never()).findByItineraryDayIdInOrderByStartTimeAscIdAsc(any());
        verify(placeRepository, never()).findAllById(any());
    }

    @Test
    void shouldThrowResourceNotFoundWhenTripDoesNotExist() {
        when(tripRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getItinerary(999L, 42L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(itineraryRepository, never()).findByTripId(any());
    }

    @Test
    void shouldThrowForbiddenWhenCallerDoesNotOwnTrip() {
        Trip trip = sampleTrip(100L, 99L, new BigDecimal("500000.00"));
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> service.getItinerary(100L, 42L))
                .isInstanceOf(ForbiddenException.class);

        verify(itineraryRepository, never()).findByTripId(any());
    }

    @Test
    void shouldReturnEmptyDaysWhenItineraryExistsWithoutDays() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1, new BigDecimal("99999.00"));
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(500L))
                .thenReturn(List.of());

        ItineraryResponseDto result = service.getItinerary(100L, 42L);

        assertThat(result.hasItinerary()).isTrue();
        assertThat(result.itineraryId()).isEqualTo(500L);
        assertThat(result.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("0.00"));
        assertThat(result.budgetExceeded()).isFalse();
        assertThat(result.days()).isEmpty();
        verify(activityRepository, never()).findByItineraryDayIdInOrderByStartTimeAscIdAsc(any());
        verify(placeRepository, never()).findAllById(any());
    }
}
