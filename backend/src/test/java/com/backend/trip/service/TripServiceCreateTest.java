package com.backend.trip.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.trip.dto.CreateTripRequest;
import com.backend.trip.dto.TripResponse;
import com.backend.trip.entity.Trip;
import com.backend.trip.entity.TripMember;
import com.backend.trip.repository.TripMemberRepository;
import com.backend.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TripServiceCreateTest {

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

    @Test
    void shouldCreateTripAndOwnerMemberWithDefaultDraftAndVnd() {
        Destination destination = new Destination();
        destination.setId(5L);
        destination.setName("Đà Nẵng");
        when(destinationRepository.findById(5L)).thenReturn(Optional.of(destination));
        when(tripRepository.save(any(Trip.class))).thenAnswer(invocation -> {
            Trip t = invocation.getArgument(0);
            t.setId(100L);
            t.setCreatedAt(Instant.now());
            t.setUpdatedAt(Instant.now());
            return t;
        });
        when(tripMemberRepository.save(any(TripMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateTripRequest request = new CreateTripRequest(
                "  Nghỉ dưỡng Đà Nẵng  ",
                5L,
                "  TP.HCM ",
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2027, 1, 2),
                new BigDecimal("12000000.00"),
                null,
                3,
                "Biển, Ẩm thực",
                "Asia/Ho_Chi_Minh"
        );

        TripResponse response = tripService.createTrip(42L, request);

        ArgumentCaptor<Trip> tripCaptor = ArgumentCaptor.forClass(Trip.class);
        verify(tripRepository).save(tripCaptor.capture());
        Trip savedTrip = tripCaptor.getValue();
        assertThat(savedTrip.getUserId()).isEqualTo(42L);
        assertThat(savedTrip.getDestinationId()).isEqualTo(5L);
        assertThat(savedTrip.getName()).isEqualTo("Nghỉ dưỡng Đà Nẵng");
        assertThat(savedTrip.getOrigin()).isEqualTo("TP.HCM");
        assertThat(savedTrip.getCurrency()).isEqualTo("VND");
        assertThat(savedTrip.getStatus()).isEqualTo("DRAFT");
        assertThat(savedTrip.getNumberOfPeople()).isEqualTo(3);

        ArgumentCaptor<TripMember> memberCaptor = ArgumentCaptor.forClass(TripMember.class);
        verify(tripMemberRepository).save(memberCaptor.capture());
        assertThat(memberCaptor.getValue().getTripId()).isEqualTo(100L);
        assertThat(memberCaptor.getValue().getUserId()).isEqualTo(42L);
        assertThat(memberCaptor.getValue().getRole()).isEqualTo("OWNER");

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.destinationName()).isEqualTo("Đà Nẵng");
        assertThat(response.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
    }

    @Test
    void shouldRejectWhenEndDateBeforeStartDateBr001() {
        CreateTripRequest request = new CreateTripRequest(
                "Invalid Dates",
                null,
                "Hà Nội",
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 12, 30),
                new BigDecimal("5000000"),
                "VND",
                1,
                null,
                null
        );

        assertThatThrownBy(() -> tripService.createTrip(42L, request))
                .isInstanceOf(BusinessValidationException.class)
                .satisfies(ex -> assertThat(((BusinessValidationException) ex).getField()).isEqualTo("endDate"));

        verify(tripRepository, never()).save(any());
        verify(tripMemberRepository, never()).save(any());
    }

    @Test
    void shouldRejectWhenInvalidTimezoneBr013() {
        CreateTripRequest request = new CreateTripRequest(
                "Invalid TZ",
                null,
                "Hà Nội",
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2026, 12, 31),
                new BigDecimal("5000000"),
                "VND",
                2,
                null,
                "Invalid/Timezone"
        );

        assertThatThrownBy(() -> tripService.createTrip(42L, request))
                .isInstanceOf(BusinessValidationException.class)
                .satisfies(ex -> assertThat(((BusinessValidationException) ex).getField()).isEqualTo("timezone"));

        verify(tripRepository, never()).save(any());
    }

    @Test
    void shouldThrowResourceNotFoundWhenDestinationIdDoesNotExist() {
        when(destinationRepository.findById(999L)).thenReturn(Optional.empty());

        CreateTripRequest request = new CreateTripRequest(
                "Missing Dest",
                999L,
                "Hà Nội",
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2026, 12, 31),
                new BigDecimal("5000000"),
                "VND",
                2,
                null,
                null
        );

        assertThatThrownBy(() -> tripService.createTrip(42L, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(tripRepository, never()).save(any());
    }
}

