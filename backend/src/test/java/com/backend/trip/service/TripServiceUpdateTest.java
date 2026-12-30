package com.backend.trip.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.trip.dto.TripUpdateResponse;
import com.backend.trip.dto.UpdateTripRequest;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripMemberRepository;
import com.backend.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TripServiceUpdateTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private TripMemberRepository tripMemberRepository;

    @Mock
    private DestinationRepository destinationRepository;

    private TripService tripService;

    @BeforeEach
    void setUp() {
        tripService = new TripService(tripRepository, tripMemberRepository, destinationRepository);
    }

    private Trip buildTrip() {
        Trip trip = new Trip();
        trip.setId(100L);
        trip.setUserId(42L);
        trip.setDestinationId(5L);
        trip.setName("Đà Nẵng 3N2Đ");
        trip.setOrigin("Hà Nội");
        trip.setStartDate(LocalDate.of(2026, 12, 30));
        trip.setEndDate(LocalDate.of(2027, 1, 2));
        trip.setBudget(new BigDecimal("15000000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setTravelStyle("Biển");
        trip.setStatus("DRAFT");
        trip.setCreatedAt(Instant.parse("2026-12-20T10:00:00Z"));
        trip.setUpdatedAt(Instant.parse("2026-12-21T10:00:00Z"));
        return trip;
    }

    private Destination destination(Long id, String name) {
        Destination destination = new Destination();
        destination.setId(id);
        destination.setName(name);
        return destination;
    }

    private UpdateTripRequest emptyRequest() {
        return new UpdateTripRequest(
                null, null, null, null, null, null, null, null, null, null, null
        );
    }

    @Test
    void shouldUpdateTripFieldsForOwner() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(destinationRepository.findById(5L)).thenReturn(Optional.of(destination(5L, "Đà Nẵng")));
        when(tripRepository.save(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateTripRequest request = new UpdateTripRequest(
                "Đà Nẵng 4N3Đ",
                null,
                "TP.HCM",
                LocalDate.of(2026, 12, 29),
                LocalDate.of(2027, 1, 4),
                new BigDecimal("20000000.00"),
                "vnd",
                3,
                "Nghỉ dưỡng",
                "planned",
                null
        );

        TripUpdateResponse response = tripService.updateTrip(42L, 100L, request);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.name()).isEqualTo("Đà Nẵng 4N3Đ");
        assertThat(response.origin()).isEqualTo("TP.HCM");
        assertThat(response.startDate()).isEqualTo(LocalDate.of(2026, 12, 29));
        assertThat(response.endDate()).isEqualTo(LocalDate.of(2027, 1, 4));
        assertThat(response.budget()).isEqualByComparingTo("20000000.00");
        assertThat(response.currency()).isEqualTo("VND");
        assertThat(response.numberOfPeople()).isEqualTo(3);
        assertThat(response.travelStyle()).isEqualTo("Nghỉ dưỡng");
        assertThat(response.status()).isEqualTo("PLANNED");
        assertThat(response.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(response.destinationName()).isEqualTo("Đà Nẵng");
        assertThat(response.activitiesOutsideTripCount()).isZero();
        assertThat(trip.getName()).isEqualTo("Đà Nẵng 4N3Đ");
        verify(tripRepository).save(trip);
        verify(tripRepository, never())
                .countActivitiesOutsideDateRange(any(), any(), any(), any(), any());
    }

    @Test
    void shouldKeepExistingValuesWhenFieldsAreNull() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(destinationRepository.findById(5L)).thenReturn(Optional.of(destination(5L, "Đà Nẵng")));
        when(tripRepository.save(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TripUpdateResponse response = tripService.updateTrip(42L, 100L, emptyRequest());

        assertThat(response.name()).isEqualTo("Đà Nẵng 3N2Đ");
        assertThat(response.origin()).isEqualTo("Hà Nội");
        assertThat(response.startDate()).isEqualTo(LocalDate.of(2026, 12, 30));
        assertThat(response.endDate()).isEqualTo(LocalDate.of(2027, 1, 2));
        assertThat(response.budget()).isEqualByComparingTo("15000000.00");
        assertThat(response.numberOfPeople()).isEqualTo(2);
        assertThat(response.status()).isEqualTo("DRAFT");
    }

    @Test
    void shouldThrowForbiddenWhenTripBelongsToAnotherUser() {
        Trip trip = buildTrip();
        trip.setUserId(99L);
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, emptyRequest()))
                .isInstanceOf(ForbiddenException.class);

        verify(tripRepository, never()).save(any(Trip.class));
    }

    @Test
    void shouldThrowNotFoundWhenTripDoesNotExist() {
        when(tripRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tripService.updateTrip(42L, 999L, emptyRequest()))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(tripRepository, never()).save(any(Trip.class));
    }

    @Test
    void shouldThrowBusinessValidationWhenEndDateBeforeStartDateWithPartialUpdate() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        UpdateTripRequest request = new UpdateTripRequest(
                null, null, null, LocalDate.of(2027, 2, 1), null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-001");

        verify(tripRepository, never()).save(any(Trip.class));
    }

    @Test
    void shouldThrowBusinessValidationWhenOnlyEndDateMovesBeforeExistingStartDate() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        UpdateTripRequest request = new UpdateTripRequest(
                null, null, null, null, LocalDate.of(2026, 12, 1), null, null, null, null, null, null
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-001");

        verify(tripRepository, never()).save(any(Trip.class));
    }

    @Test
    void shouldThrowBusinessValidationWhenBudgetIsNotPositive() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        UpdateTripRequest request = new UpdateTripRequest(
                null, null, null, null, null, new BigDecimal("0"), null, null, null, null, null
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-002");
    }

    @Test
    void shouldThrowBusinessValidationWhenNumberOfPeopleIsBelowOne() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        UpdateTripRequest request = new UpdateTripRequest(
                null, null, null, null, null, null, null, 0, null, null, null
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-003");
    }

    @Test
    void shouldThrowBusinessValidationWhenStatusIsInvalid() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        UpdateTripRequest request = new UpdateTripRequest(
                null, null, null, null, null, null, null, null, null, "INVALID", null
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void shouldThrowBusinessValidationWhenTimezoneIsInvalid() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        UpdateTripRequest request = new UpdateTripRequest(
                null, null, null, null, null, null, null, null, null, null, "Mars/Olympus"
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-013");
    }

    @Test
    void shouldThrowNotFoundWhenNewDestinationDoesNotExist() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(destinationRepository.findById(77L)).thenReturn(Optional.empty());

        UpdateTripRequest request = new UpdateTripRequest(
                null, 77L, null, null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldThrowBusinessValidationWhenNameIsBlank() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        UpdateTripRequest request = new UpdateTripRequest(
                "   ", null, null, null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> tripService.updateTrip(42L, 100L, request))
                .isInstanceOf(BusinessValidationException.class);
    }

    @Test
    void shouldCountActivitiesOutsideNewRangeWhenDatesAreShortened() {
        Trip trip = buildTrip();
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(destinationRepository.findById(5L)).thenReturn(Optional.of(destination(5L, "Đà Nẵng")));
        when(tripRepository.save(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(tripRepository.countActivitiesOutsideDateRange(
                eq(100L),
                eq(LocalDate.of(2026, 12, 31)),
                eq(LocalDate.of(2027, 1, 1)),
                eq(LocalDateTime.of(2026, 12, 31, 0, 0)),
                eq(LocalDateTime.of(2027, 1, 2, 0, 0))
        )).thenReturn(2L);

        UpdateTripRequest request = new UpdateTripRequest(
                null, null, null,
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1),
                null, null, null, null, null, null
        );

        TripUpdateResponse response = tripService.updateTrip(42L, 100L, request);

        assertThat(response.startDate()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(response.endDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(response.activitiesOutsideTripCount()).isEqualTo(2L);
        verify(tripRepository).countActivitiesOutsideDateRange(
                100L,
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1),
                LocalDateTime.of(2026, 12, 31, 0, 0),
                LocalDateTime.of(2027, 1, 2, 0, 0)
        );
    }
}
