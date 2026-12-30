package com.backend.trip.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.BusinessValidationException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.trip.dto.TripPageResponse;
import com.backend.trip.dto.TripResponse;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripMemberRepository;
import com.backend.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class TripServiceListTest {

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

    private Trip buildTrip(Long id, Long userId, Long destinationId, String status) {
        Trip trip = new Trip();
        trip.setId(id);
        trip.setUserId(userId);
        trip.setDestinationId(destinationId);
        trip.setName("Chuyến đi " + id);
        trip.setOrigin("Hà Nội");
        trip.setStartDate(LocalDate.of(2026, 12, 30));
        trip.setEndDate(LocalDate.of(2027, 1, 2));
        trip.setBudget(new BigDecimal("12000000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setTravelStyle("Biển");
        trip.setStatus(status);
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
    void shouldReturnOnlyCurrentUserTripsAndMapFields() {
        Trip first = buildTrip(1L, 42L, 5L, "DRAFT");
        Trip second = buildTrip(2L, 42L, 6L, "PLANNED");
        Page<Trip> page = new PageImpl<>(List.of(first, second), PageRequest.of(0, 12), 2);
        when(tripRepository.findByUserIdOrderByUpdatedAtDesc(eq(42L), any(Pageable.class)))
                .thenReturn(page);
        when(destinationRepository.findAllById(any()))
                .thenReturn(List.of(destination(5L, "Đà Nẵng"), destination(6L, "Hội An")));

        TripPageResponse response = tripService.listTrips(42L, null, 0, 12);

        verify(tripRepository).findByUserIdOrderByUpdatedAtDesc(eq(42L), eq(PageRequest.of(0, 12)));
        verify(tripRepository, never()).findByUserIdAndStatusOrderByUpdatedAtDesc(any(), any(), any());

        assertThat(response.items()).hasSize(2);
        TripResponse firstDto = response.items().get(0);
        assertThat(firstDto.id()).isEqualTo(1L);
        assertThat(firstDto.userId()).isEqualTo(42L);
        assertThat(firstDto.destinationId()).isEqualTo(5L);
        assertThat(firstDto.destinationName()).isEqualTo("Đà Nẵng");
        assertThat(firstDto.name()).isEqualTo("Chuyến đi 1");
        assertThat(firstDto.status()).isEqualTo("DRAFT");
        assertThat(firstDto.budget()).isEqualByComparingTo("12000000.00");
        assertThat(firstDto.currency()).isEqualTo("VND");
        assertThat(firstDto.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(response.items().get(1).destinationName()).isEqualTo("Hội An");
    }

    @Test
    void shouldLoadDestinationNamesInOneBatchQuery() {
        Trip first = buildTrip(1L, 42L, 5L, "DRAFT");
        Trip second = buildTrip(2L, 42L, 6L, "DRAFT");
        Page<Trip> page = new PageImpl<>(List.of(first, second), PageRequest.of(0, 12), 2);
        when(tripRepository.findByUserIdOrderByUpdatedAtDesc(eq(42L), any(Pageable.class)))
                .thenReturn(page);
        when(destinationRepository.findAllById(any()))
                .thenReturn(List.of(destination(5L, "Đà Nẵng"), destination(6L, "Hội An")));

        tripService.listTrips(42L, null, 0, 12);

        verify(destinationRepository, org.mockito.Mockito.times(1)).findAllById(any());
        verify(destinationRepository, never()).findById(any());
    }

    @Test
    void shouldHandleTripsWithoutDestination() {
        Trip trip = buildTrip(1L, 42L, null, "DRAFT");
        Page<Trip> page = new PageImpl<>(List.of(trip), PageRequest.of(0, 12), 1);
        when(tripRepository.findByUserIdOrderByUpdatedAtDesc(eq(42L), any(Pageable.class)))
                .thenReturn(page);

        TripPageResponse response = tripService.listTrips(42L, null, 0, 12);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).destinationId()).isNull();
        assertThat(response.items().get(0).destinationName()).isNull();
        verify(destinationRepository, never()).findAllById(any());
    }

    @Test
    void shouldFilterByStatusWhenStatusIsProvided() {
        Trip trip = buildTrip(1L, 42L, 5L, "PLANNED");
        Page<Trip> page = new PageImpl<>(List.of(trip), PageRequest.of(0, 12), 1);
        when(tripRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(
                eq(42L), eq("PLANNED"), any(Pageable.class))).thenReturn(page);
        when(destinationRepository.findAllById(any())).thenReturn(List.of(destination(5L, "Đà Nẵng")));

        TripPageResponse response = tripService.listTrips(42L, "planned", 0, 12);

        verify(tripRepository).findByUserIdAndStatusOrderByUpdatedAtDesc(
                eq(42L), eq("PLANNED"), eq(PageRequest.of(0, 12)));
        verify(tripRepository, never()).findByUserIdOrderByUpdatedAtDesc(any(), any());
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).status()).isEqualTo("PLANNED");
    }

    @Test
    void shouldRejectInvalidStatusWithBusinessValidation() {
        assertThatThrownBy(() -> tripService.listTrips(42L, "INVALID", 0, 12))
                .isInstanceOf(BusinessValidationException.class)
                .satisfies(ex -> assertThat(((BusinessValidationException) ex).getField()).isEqualTo("status"));

        verify(tripRepository, never()).findByUserIdOrderByUpdatedAtDesc(any(), any());
        verify(tripRepository, never()).findByUserIdAndStatusOrderByUpdatedAtDesc(any(), any(), any());
    }

    @Test
    void shouldRejectPageSizeAboveMaxAndNegativePage() {
        assertThatThrownBy(() -> tripService.listTrips(42L, null, 0, 51))
                .isInstanceOf(BusinessValidationException.class)
                .satisfies(ex -> assertThat(((BusinessValidationException) ex).getField()).isEqualTo("size"));

        assertThatThrownBy(() -> tripService.listTrips(42L, null, -1, 12))
                .isInstanceOf(BusinessValidationException.class)
                .satisfies(ex -> assertThat(((BusinessValidationException) ex).getField()).isEqualTo("page"));

        verify(tripRepository, never()).findByUserIdOrderByUpdatedAtDesc(any(), any());
    }

    @Test
    void shouldReturnPaginationMetadata() {
        Trip trip = buildTrip(3L, 42L, 5L, "DRAFT");
        Page<Trip> page = new PageImpl<>(List.of(trip), PageRequest.of(1, 2), 5);
        when(tripRepository.findByUserIdOrderByUpdatedAtDesc(eq(42L), any(Pageable.class)))
                .thenReturn(page);
        when(destinationRepository.findAllById(any())).thenReturn(List.of(destination(5L, "Đà Nẵng")));

        TripPageResponse response = tripService.listTrips(42L, null, 1, 2);

        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.items()).hasSize(1);
    }
}
