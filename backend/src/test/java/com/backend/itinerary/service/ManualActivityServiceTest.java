package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.common.exception.ScheduleConflictException;
import com.backend.itinerary.dto.ActivityUpsertRequest;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.dto.ReorderActivitiesRequest;
import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.entity.ItineraryVersion;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.itinerary.repository.ItineraryVersionRepository;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ManualActivityServiceTest {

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
    @Mock
    private ItineraryVersionRepository itineraryVersionRepository;

    private ManualActivityService service;

    @BeforeEach
    void setUp() {
        ItineraryVersionService versionService = new ItineraryVersionService(
                itineraryVersionRepository,
                JsonMapper.builder().findAndAddModules().build()
        );
        service = new ManualActivityService(
                tripRepository,
                itineraryRepository,
                itineraryDayRepository,
                activityRepository,
                placeRepository,
                new DailyScheduleValidator(),
                versionService
        );
        lenient().when(itineraryRepository.save(any(Itinerary.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        lenient().when(itineraryVersionRepository.save(any(ItineraryVersion.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        lenient().when(activityRepository.save(any(Activity.class)))
                .thenAnswer(inv -> {
                    Activity a = inv.getArgument(0);
                    if (a.getId() == null) {
                        a.setId(699L);
                    }
                    return a;
                });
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

    private Itinerary sampleItinerary(Long id, Long tripId, int version) {
        Itinerary itinerary = new Itinerary();
        itinerary.setId(id);
        itinerary.setTripId(tripId);
        itinerary.setCurrentVersion(version);
        itinerary.setStatus("ACTIVE");
        itinerary.setTotalEstimatedCost(new BigDecimal("200000.00"));
        return itinerary;
    }

    private ItineraryDay sampleDay(Long id, Long itineraryId, int dayNumber, LocalDate date) {
        ItineraryDay day = new ItineraryDay();
        day.setId(id);
        day.setItineraryId(itineraryId);
        day.setDayNumber(dayNumber);
        day.setDate(date);
        day.setSummary("Ngày " + dayNumber);
        return day;
    }

    private Activity sampleActivity(
            Long id,
            Long dayId,
            Long placeId,
            String title,
            LocalDate date,
            LocalTime start,
            LocalTime end,
            BigDecimal cost,
            String notes
    ) {
        Activity activity = new Activity();
        activity.setId(id);
        activity.setItineraryDayId(dayId);
        activity.setPlaceId(placeId);
        activity.setTitle(title);
        activity.setDescription("Mô tả " + title);
        activity.setStartTime(date.atTime(start));
        activity.setEndTime(date.atTime(end));
        activity.setEstimatedCost(cost);
        activity.setNotes(notes);
        activity.setStatus("PLANNED");
        return activity;
    }

    private Place samplePlace(Long id, String name, String address, boolean verified) {
        Place place = new Place();
        place.setId(id);
        place.setDestinationId(5L);
        place.setName(name);
        place.setAddress(address);
        place.setLatitude(new BigDecimal("16.0606000"));
        place.setLongitude(new BigDecimal("108.2235000"));
        place.setIsVerified(verified);
        return place;
    }

    @Test
    void shouldAddActivityRecalculateCostIncrementVersionAndCreateSnapshot() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));
        Activity existing = sampleActivity(
                601L, 501L, null, "Ăn sáng",
                day1.getDate(), LocalTime.of(8, 0), LocalTime.of(9, 0),
                new BigDecimal("200000.00"), "Địa điểm: Quán Bà Mua"
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L))
                .thenReturn(List.of(existing));
        when(itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(500L))
                .thenReturn(List.of(day1));
        when(activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(List.of(501L)))
                .thenAnswer(inv -> {
                    Activity added = sampleActivity(
                            699L, 501L, null, "Bảo tàng Chăm",
                            day1.getDate(), LocalTime.of(10, 0), LocalTime.of(11, 30),
                            new BigDecimal("350000.00"), "Địa điểm: Bảo tàng Chăm | Mang máy ảnh"
                    );
                    return List.of(existing, added);
                });

        ActivityUpsertRequest request = new ActivityUpsertRequest(
                "Bảo tàng Chăm",
                "Tham quan điêu khắc Chăm",
                "Bảo tàng Chăm",
                null,
                LocalTime.of(10, 0),
                LocalTime.of(11, 30),
                new BigDecimal("350000"),
                "Mang máy ảnh"
        );

        ItineraryResponseDto response = service.addActivity(100L, 501L, 42L, request);

        ArgumentCaptor<Activity> actCaptor = ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository).save(actCaptor.capture());
        Activity saved = actCaptor.getValue();
        assertThat(saved.getItineraryDayId()).isEqualTo(501L);
        assertThat(saved.getTitle()).isEqualTo("Bảo tàng Chăm");
        assertThat(saved.getStartTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 10, 0));
        assertThat(saved.getEndTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 11, 30));
        assertThat(saved.getEstimatedCost()).isEqualByComparingTo(new BigDecimal("350000.00"));
        assertThat(saved.getNotes()).isEqualTo("Địa điểm: Bảo tàng Chăm | Mang máy ảnh");
        assertThat(saved.getStatus()).isEqualTo("PLANNED");

        assertThat(itinerary.getCurrentVersion()).isEqualTo(2);
        assertThat(itinerary.getTotalEstimatedCost()).isEqualByComparingTo(new BigDecimal("550000.00"));

        ArgumentCaptor<ItineraryVersion> versionCaptor = ArgumentCaptor.forClass(ItineraryVersion.class);
        verify(itineraryVersionRepository).save(versionCaptor.capture());
        assertThat(versionCaptor.getValue().getVersionNumber()).isEqualTo(2);
        assertThat(versionCaptor.getValue().getCreatedBy()).isEqualTo(42L);
        assertThat(versionCaptor.getValue().getSnapshot()).contains("Bảo tàng Chăm");

        assertThat(response.currentVersion()).isEqualTo(2);
        assertThat(response.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("550000.00"));
        assertThat(response.budgetExceeded()).isTrue();
    }

    @Test
    void shouldThrowScheduleConflict409WhenAddingOverlappingActivity() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));
        Activity existing = sampleActivity(
                601L, 501L, null, "Ăn sáng",
                day1.getDate(), LocalTime.of(8, 0), LocalTime.of(10, 0),
                new BigDecimal("200000.00"), null
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L))
                .thenReturn(List.of(existing));

        ActivityUpsertRequest request = new ActivityUpsertRequest(
                "Trùng giờ", null, null, null,
                LocalTime.of(9, 30), LocalTime.of(11, 0),
                new BigDecimal("100000"), null
        );

        assertThatThrownBy(() -> service.addActivity(100L, 501L, 42L, request))
                .isInstanceOf(ScheduleConflictException.class);

        verify(activityRepository, never()).save(any());
        verify(itineraryRepository, never()).save(any());
        verify(itineraryVersionRepository, never()).save(any());
    }

    @Test
    void shouldThrowBusinessValidationWhenEndTimeNotAfterStartTime() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L)).thenReturn(List.of());

        ActivityUpsertRequest equalTimes = new ActivityUpsertRequest(
                "Sai giờ", null, null, null,
                LocalTime.of(10, 0), LocalTime.of(10, 0),
                BigDecimal.ZERO, null
        );
        ActivityUpsertRequest reversedTimes = new ActivityUpsertRequest(
                "Sai giờ", null, null, null,
                LocalTime.of(10, 0), LocalTime.of(9, 0),
                BigDecimal.ZERO, null
        );

        assertThatThrownBy(() -> service.addActivity(100L, 501L, 42L, equalTimes))
                .isInstanceOf(BusinessValidationException.class);
        assertThatThrownBy(() -> service.addActivity(100L, 501L, 42L, reversedTimes))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void shouldThrowBusinessValidationWhenDayDateOutsideTripRange() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay outOfRangeDay = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 25));

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(outOfRangeDay));

        ActivityUpsertRequest request = new ActivityUpsertRequest(
                "Hoạt động", null, null, null,
                LocalTime.of(9, 0), LocalTime.of(10, 0),
                BigDecimal.ZERO, null
        );

        assertThatThrownBy(() -> service.addActivity(100L, 501L, 42L, request))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void shouldUpdateSameActivityShiftingTimeWithoutSelfOverlapConflictAndPreservePlace() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));
        Place place = samplePlace(11L, "Bảo tàng Chăm", "Số 02 Đường 2/9", true);
        Activity act1 = sampleActivity(
                601L, 501L, 11L, "Bảo tàng Chăm",
                day1.getDate(), LocalTime.of(8, 0), LocalTime.of(9, 0),
                new BigDecimal("120000.00"), "Địa điểm: Số 02 Đường 2/9"
        );
        Activity act2 = sampleActivity(
                602L, 501L, null, "Cà phê",
                day1.getDate(), LocalTime.of(10, 0), LocalTime.of(11, 0),
                new BigDecimal("80000.00"), null
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(activityRepository.findById(601L)).thenReturn(Optional.of(act1));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L))
                .thenReturn(List.of(act1, act2));
        when(placeRepository.findById(11L)).thenReturn(Optional.of(place));
        when(itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(500L))
                .thenReturn(List.of(day1));
        when(activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(List.of(501L)))
                .thenReturn(List.of(act1, act2));
        when(placeRepository.findAllById(Set.of(11L))).thenReturn(List.of(place));

        ActivityUpsertRequest request = new ActivityUpsertRequest(
                "Bảo tàng Chăm (cập nhật)",
                "Xem triển lãm mới",
                "Số 02 Đường 2/9",
                null,
                LocalTime.of(8, 15),
                LocalTime.of(9, 15),
                new BigDecimal("150000"),
                "Đi sớm"
        );

        ItineraryResponseDto response = service.updateActivity(100L, 601L, 42L, request);

        assertThat(act1.getPlaceId()).isEqualTo(11L);
        assertThat(act1.getStartTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 8, 15));
        assertThat(act1.getEndTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 9, 15));
        assertThat(act1.getTitle()).isEqualTo("Bảo tàng Chăm (cập nhật)");
        assertThat(act1.getNotes()).isEqualTo("Địa điểm: Số 02 Đường 2/9 | Đi sớm");
        assertThat(response.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("230000.00"));
        assertThat(response.currentVersion()).isEqualTo(2);
        assertThat(response.days().get(0).activities().get(0).isVerified()).isTrue();
        verify(itineraryVersionRepository).save(any(ItineraryVersion.class));
    }

    @Test
    void shouldThrowScheduleConflictWhenUpdateOverlapsOtherActivity() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));
        Activity act1 = sampleActivity(
                601L, 501L, null, "A1",
                day1.getDate(), LocalTime.of(8, 0), LocalTime.of(9, 0),
                BigDecimal.ZERO, null
        );
        Activity act2 = sampleActivity(
                602L, 501L, null, "A2",
                day1.getDate(), LocalTime.of(10, 0), LocalTime.of(11, 0),
                BigDecimal.ZERO, null
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(activityRepository.findById(601L)).thenReturn(Optional.of(act1));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L))
                .thenReturn(List.of(act1, act2));

        ActivityUpsertRequest request = new ActivityUpsertRequest(
                "A1", null, null, null,
                LocalTime.of(9, 30), LocalTime.of(10, 30),
                BigDecimal.ZERO, null
        );

        assertThatThrownBy(() -> service.updateActivity(100L, 601L, 42L, request))
                .isInstanceOf(ScheduleConflictException.class);
        verify(activityRepository, never()).save(any());
        verify(itineraryVersionRepository, never()).save(any());
    }

    @Test
    void shouldDeleteActivityRecalculateCostAndRecordSnapshot() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));
        Activity act1 = sampleActivity(
                601L, 501L, null, "Xóa tôi",
                day1.getDate(), LocalTime.of(8, 0), LocalTime.of(9, 0),
                new BigDecimal("200000.00"), null
        );
        Activity act2 = sampleActivity(
                602L, 501L, null, "Giữ lại",
                day1.getDate(), LocalTime.of(10, 0), LocalTime.of(11, 0),
                new BigDecimal("150000.00"), null
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(activityRepository.findById(601L)).thenReturn(Optional.of(act1));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(500L))
                .thenReturn(List.of(day1));
        when(activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(List.of(501L)))
                .thenReturn(List.of(act2));

        ItineraryResponseDto response = service.deleteActivity(100L, 601L, 42L);

        verify(activityRepository).delete(act1);
        assertThat(itinerary.getCurrentVersion()).isEqualTo(2);
        assertThat(itinerary.getTotalEstimatedCost()).isEqualByComparingTo(new BigDecimal("150000.00"));
        assertThat(response.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("150000.00"));
        assertThat(response.budgetExceeded()).isFalse();
        verify(itineraryVersionRepository).save(any(ItineraryVersion.class));
    }

    @Test
    void shouldReorderActivitiesReassigningSortedTimeSlotsAndRecordingVersion() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));
        Activity a1 = sampleActivity(
                601L, 501L, null, "A1",
                day1.getDate(), LocalTime.of(8, 0), LocalTime.of(9, 0),
                new BigDecimal("100000.00"), null
        );
        Activity a2 = sampleActivity(
                602L, 501L, null, "A2",
                day1.getDate(), LocalTime.of(9, 30), LocalTime.of(11, 0),
                new BigDecimal("100000.00"), null
        );
        Activity a3 = sampleActivity(
                603L, 501L, null, "A3",
                day1.getDate(), LocalTime.of(16, 0), LocalTime.of(18, 0),
                new BigDecimal("100000.00"), null
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L))
                .thenReturn(List.of(a1, a2, a3));
        when(itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(500L))
                .thenReturn(List.of(day1));
        when(activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(List.of(501L)))
                .thenReturn(List.of(a2, a1, a3));

        ItineraryResponseDto response = service.reorderActivities(
                100L,
                501L,
                42L,
                new ReorderActivitiesRequest(List.of(602L, 601L, 603L))
        );

        assertThat(a2.getStartTime().toLocalTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(a2.getEndTime().toLocalTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(a1.getStartTime().toLocalTime()).isEqualTo(LocalTime.of(9, 30));
        assertThat(a1.getEndTime().toLocalTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(a3.getStartTime().toLocalTime()).isEqualTo(LocalTime.of(16, 0));
        assertThat(a3.getEndTime().toLocalTime()).isEqualTo(LocalTime.of(18, 0));
        assertThat(response.currentVersion()).isEqualTo(2);
        assertThat(response.days().get(0).activities())
                .extracting(ItineraryResponseDto.ActivityResponse::id)
                .containsExactly(602L, 601L, 603L);
        verify(itineraryVersionRepository).save(any(ItineraryVersion.class));
    }

    @Test
    void shouldRejectReorderWithDuplicateOrMismatchedActivityIds() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay day1 = sampleDay(501L, 500L, 1, LocalDate.of(2026, 12, 20));
        Activity a1 = sampleActivity(
                601L, 501L, null, "A1",
                day1.getDate(), LocalTime.of(8, 0), LocalTime.of(9, 0),
                BigDecimal.ZERO, null
        );
        Activity a2 = sampleActivity(
                602L, 501L, null, "A2",
                day1.getDate(), LocalTime.of(10, 0), LocalTime.of(11, 0),
                BigDecimal.ZERO, null
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findById(501L)).thenReturn(Optional.of(day1));
        when(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(501L))
                .thenReturn(List.of(a1, a2));

        assertThatThrownBy(() -> service.reorderActivities(
                100L, 501L, 42L, new ReorderActivitiesRequest(List.of(601L, 601L))
        )).isInstanceOf(BusinessValidationException.class);

        assertThatThrownBy(() -> service.reorderActivities(
                100L, 501L, 42L, new ReorderActivitiesRequest(List.of(601L))
        )).isInstanceOf(BusinessValidationException.class);

        assertThatThrownBy(() -> service.reorderActivities(
                100L, 501L, 42L, new ReorderActivitiesRequest(List.of(601L, 999L))
        )).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldThrowForbiddenWhenCallerIsNotTripOwner() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));

        ActivityUpsertRequest req = new ActivityUpsertRequest(
                "A", null, null, null,
                LocalTime.of(8, 0), LocalTime.of(9, 0),
                BigDecimal.ZERO, null
        );

        assertThatThrownBy(() -> service.addActivity(100L, 501L, 99L, req))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.updateActivity(100L, 601L, 99L, req))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.deleteActivity(100L, 601L, 99L))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.reorderActivities(
                100L, 501L, 99L, new ReorderActivitiesRequest(List.of(601L))
        )).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void shouldThrowResourceNotFoundOnCrossTripActivityOrDayTampering() {
        Trip trip = sampleTrip(100L, 42L, new BigDecimal("500000.00"));
        Itinerary itinerary = sampleItinerary(500L, 100L, 1);
        ItineraryDay foreignDay = sampleDay(901L, 999L, 1, LocalDate.of(2026, 12, 20));
        Activity foreignActivity = sampleActivity(
                801L, 901L, null, "Foreign",
                LocalDate.of(2026, 12, 20), LocalTime.of(8, 0), LocalTime.of(9, 0),
                BigDecimal.ZERO, null
        );

        when(tripRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(trip));
        when(itineraryRepository.findByTripId(100L)).thenReturn(Optional.of(itinerary));
        when(itineraryDayRepository.findById(901L)).thenReturn(Optional.of(foreignDay));
        when(activityRepository.findById(801L)).thenReturn(Optional.of(foreignActivity));

        ActivityUpsertRequest req = new ActivityUpsertRequest(
                "A", null, null, null,
                LocalTime.of(8, 0), LocalTime.of(9, 0),
                BigDecimal.ZERO, null
        );

        assertThatThrownBy(() -> service.addActivity(100L, 901L, 42L, req))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.reorderActivities(
                100L, 901L, 42L, new ReorderActivitiesRequest(List.of(801L))
        )).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.updateActivity(100L, 801L, 42L, req))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.deleteActivity(100L, 801L, 42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
