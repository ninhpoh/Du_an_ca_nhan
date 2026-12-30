package com.backend.trip.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.trip.dto.TripDetailResponse;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripMemberRepository;
import com.backend.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TripServiceDetailTest {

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

    private Trip buildTrip(Long id, Long userId, Long destinationId, LocalDate start, LocalDate end) {
        Trip trip = new Trip();
        trip.setId(id);
        trip.setUserId(userId);
        trip.setDestinationId(destinationId);
        trip.setName("Đà Nẵng 3N2Đ");
        trip.setOrigin("Hà Nội");
        trip.setStartDate(start);
        trip.setEndDate(end);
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

    @Test
    void shouldReturnTripDetailWithInclusiveDurationAndDestinationForOwner() {
        Trip trip = buildTrip(
                100L,
                42L,
                5L,
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2027, 1, 1)
        );
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));
        when(destinationRepository.findById(5L)).thenReturn(Optional.of(destination(5L, "Đà Nẵng")));

        TripDetailResponse response = tripService.getTripDetail(42L, 100L);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.userId()).isEqualTo(42L);
        assertThat(response.destinationId()).isEqualTo(5L);
        assertThat(response.destinationName()).isEqualTo("Đà Nẵng");
        assertThat(response.name()).isEqualTo("Đà Nẵng 3N2Đ");
        assertThat(response.origin()).isEqualTo("Hà Nội");
        assertThat(response.startDate()).isEqualTo(LocalDate.of(2026, 12, 30));
        assertThat(response.endDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(response.budget()).isEqualByComparingTo("15000000.00");
        assertThat(response.currency()).isEqualTo("VND");
        assertThat(response.numberOfPeople()).isEqualTo(2);
        assertThat(response.travelStyle()).isEqualTo("Biển");
        assertThat(response.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(response.status()).isEqualTo("DRAFT");
        assertThat(response.createdAt()).isEqualTo(Instant.parse("2026-12-20T10:00:00Z"));
        assertThat(response.updatedAt()).isEqualTo(Instant.parse("2026-12-21T10:00:00Z"));
        assertThat(response.durationDays()).isEqualTo(3L);
        assertThat(response.destination()).isNotNull();
        assertThat(response.destination().id()).isEqualTo(5L);
        assertThat(response.destination().name()).isEqualTo("Đà Nẵng");
    }

    @Test
    void shouldReturnDurationOneDayForSingleDayTripWithoutDestination() {
        Trip trip = buildTrip(
                101L,
                42L,
                null,
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2026, 12, 30)
        );
        when(tripRepository.findById(101L)).thenReturn(Optional.of(trip));

        TripDetailResponse response = tripService.getTripDetail(42L, 101L);

        assertThat(response.durationDays()).isEqualTo(1L);
        assertThat(response.destinationId()).isNull();
        assertThat(response.destinationName()).isNull();
        assertThat(response.destination()).isNull();
        verify(destinationRepository, never()).findById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldReturnNullDestinationWhenDestinationRowIsMissing() {
        Trip trip = buildTrip(
                102L,
                42L,
                9L,
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2026, 12, 31)
        );
        when(tripRepository.findById(102L)).thenReturn(Optional.of(trip));
        when(destinationRepository.findById(9L)).thenReturn(Optional.empty());

        TripDetailResponse response = tripService.getTripDetail(42L, 102L);

        assertThat(response.destinationId()).isEqualTo(9L);
        assertThat(response.destinationName()).isNull();
        assertThat(response.destination()).isNull();
        assertThat(response.durationDays()).isEqualTo(2L);
    }

    @Test
    void shouldThrowForbiddenWhenTripBelongsToAnotherUser() {
        Trip trip = buildTrip(
                100L,
                99L,
                5L,
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2027, 1, 1)
        );
        when(tripRepository.findById(100L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> tripService.getTripDetail(42L, 100L))
                .isInstanceOf(ForbiddenException.class);

        verify(destinationRepository, never()).findById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldThrowNotFoundWhenTripDoesNotExist() {
        when(tripRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tripService.getTripDetail(42L, 999L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(destinationRepository, never()).findById(org.mockito.ArgumentMatchers.any());
    }
}
