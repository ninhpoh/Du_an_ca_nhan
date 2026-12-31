package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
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
import com.backend.user.entity.AppUser;
import com.backend.user.repository.AppUserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ItineraryQueryIntegrationTest {

    @Autowired
    private ItineraryQueryService itineraryQueryService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private DestinationRepository destinationRepository;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private ItineraryRepository itineraryRepository;

    @Autowired
    private ItineraryDayRepository itineraryDayRepository;

    @Autowired
    private ActivityRepository activityRepository;

    private AppUser createUser(String name) {
        AppUser user = new AppUser();
        user.setFullName(name);
        user.setEmail("query-it-" + UUID.randomUUID() + "@example.com");
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setStatus("ACTIVE");
        return appUserRepository.saveAndFlush(user);
    }

    private Trip createTrip(Long userId, Long destinationId, BigDecimal budget) {
        Trip trip = new Trip();
        trip.setUserId(userId);
        trip.setDestinationId(destinationId);
        trip.setName("Đà Nẵng FR-041");
        trip.setOrigin("Hà Nội");
        trip.setStartDate(LocalDate.of(2026, 12, 20));
        trip.setEndDate(LocalDate.of(2026, 12, 21));
        trip.setBudget(budget);
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setTravelStyle("Khám phá");
        trip.setStatus("PLANNED");
        return tripRepository.saveAndFlush(trip);
    }

    @Test
    void shouldLoadMultiDayItineraryWithPlacesSortedAndBudgetComputed() {
        AppUser owner = createUser("Owner");
        Destination destination = new Destination();
        destination.setName("Đà Nẵng Query IT");
        destination.setCountry("Việt Nam");
        destination = destinationRepository.saveAndFlush(destination);

        Place verifiedPlace = new Place();
        verifiedPlace.setDestinationId(destination.getId());
        verifiedPlace.setName("Cầu Rồng");
        verifiedPlace.setAddress("Cầu Rồng, Hải Châu, Đà Nẵng");
        verifiedPlace.setLatitude(new BigDecimal("16.0612000"));
        verifiedPlace.setLongitude(new BigDecimal("108.2275000"));
        verifiedPlace.setIsVerified(true);
        verifiedPlace = placeRepository.saveAndFlush(verifiedPlace);

        Place unverifiedPlace = new Place();
        unverifiedPlace.setDestinationId(destination.getId());
        unverifiedPlace.setName("Quán Ăn Mới");
        unverifiedPlace.setIsVerified(false);
        unverifiedPlace = placeRepository.saveAndFlush(unverifiedPlace);

        Trip trip = createTrip(owner.getId(), destination.getId(), new BigDecimal("500000.00"));

        Itinerary itinerary = new Itinerary();
        itinerary.setTripId(trip.getId());
        itinerary.setCurrentVersion(3);
        itinerary.setStatus("ACTIVE");
        itinerary.setTotalEstimatedCost(BigDecimal.ZERO);
        itinerary = itineraryRepository.saveAndFlush(itinerary);

        ItineraryDay day2 = new ItineraryDay();
        day2.setItineraryId(itinerary.getId());
        day2.setDayNumber(2);
        day2.setDate(LocalDate.of(2026, 12, 21));
        day2.setSummary("Ngày 2");
        day2 = itineraryDayRepository.saveAndFlush(day2);

        ItineraryDay day1 = new ItineraryDay();
        day1.setItineraryId(itinerary.getId());
        day1.setDayNumber(1);
        day1.setDate(LocalDate.of(2026, 12, 20));
        day1.setSummary("Ngày 1");
        day1 = itineraryDayRepository.saveAndFlush(day1);

        Activity actLate = new Activity();
        actLate.setItineraryDayId(day1.getId());
        actLate.setPlaceId(verifiedPlace.getId());
        actLate.setTitle("Ngắm Cầu Rồng");
        actLate.setStartTime(LocalDateTime.of(2026, 12, 20, 19, 30));
        actLate.setEndTime(LocalDateTime.of(2026, 12, 20, 21, 0));
        actLate.setEstimatedCost(new BigDecimal("300000.00"));
        actLate.setStatus("PLANNED");
        activityRepository.saveAndFlush(actLate);

        Activity actEarly = new Activity();
        actEarly.setItineraryDayId(day1.getId());
        actEarly.setPlaceId(unverifiedPlace.getId());
        actEarly.setTitle("Ăn sáng");
        actEarly.setStartTime(LocalDateTime.of(2026, 12, 20, 8, 0));
        actEarly.setEndTime(LocalDateTime.of(2026, 12, 20, 9, 0));
        actEarly.setEstimatedCost(new BigDecimal("250000.00"));
        actEarly.setStatus("PLANNED");
        activityRepository.saveAndFlush(actEarly);

        Activity actDay2 = new Activity();
        actDay2.setItineraryDayId(day2.getId());
        actDay2.setTitle("Dạo biển tự do");
        actDay2.setStartTime(LocalDateTime.of(2026, 12, 21, 9, 0));
        actDay2.setEndTime(LocalDateTime.of(2026, 12, 21, 11, 0));
        actDay2.setEstimatedCost(new BigDecimal("100000.00"));
        actDay2.setNotes("Địa điểm: Bãi biển Mỹ Khê | Buổi sáng");
        actDay2.setStatus("PLANNED");
        activityRepository.saveAndFlush(actDay2);

        ItineraryResponseDto response = itineraryQueryService.getItinerary(trip.getId(), owner.getId());

        assertThat(response.hasItinerary()).isTrue();
        assertThat(response.currentVersion()).isEqualTo(3);
        assertThat(response.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("650000.00"));
        assertThat(response.budget()).isEqualByComparingTo(new BigDecimal("500000.00"));
        assertThat(response.budgetExceeded()).isTrue();
        assertThat(response.isEstimated()).isTrue();
        assertThat(response.days()).extracting(ItineraryResponseDto.DayResponse::dayNumber)
                .containsExactly(1, 2);

        assertThat(response.days().get(0).activities())
                .extracting(ItineraryResponseDto.ActivityResponse::startTime)
                .containsExactly(LocalTime.of(8, 0), LocalTime.of(19, 30));
        assertThat(response.days().get(0).activities().get(0).isVerified()).isFalse();
        assertThat(response.days().get(0).activities().get(0).location()).isEqualTo("Quán Ăn Mới");
        assertThat(response.days().get(0).activities().get(1).isVerified()).isTrue();
        assertThat(response.days().get(0).activities().get(1).location())
                .isEqualTo("Cầu Rồng, Hải Châu, Đà Nẵng");
        assertThat(response.days().get(0).activities().get(1).latitude()).isEqualTo(16.0612);
        assertThat(response.days().get(0).activities().get(1).longitude()).isEqualTo(108.2275);

        assertThat(response.days().get(1).activities().get(0).location()).isEqualTo("Bãi biển Mỹ Khê");
        assertThat(response.days().get(1).activities().get(0).isVerified()).isFalse();
    }

    @Test
    void shouldReturnEmptyStateWhenTripHasNoItinerary() {
        AppUser owner = createUser("Owner Empty");
        Trip trip = createTrip(owner.getId(), null, new BigDecimal("1000000.00"));

        ItineraryResponseDto response = itineraryQueryService.getItinerary(trip.getId(), owner.getId());

        assertThat(response.hasItinerary()).isFalse();
        assertThat(response.itineraryId()).isNull();
        assertThat(response.days()).isEmpty();
        assertThat(response.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("0.00"));
        assertThat(response.budget()).isEqualByComparingTo(new BigDecimal("1000000.00"));
        assertThat(response.budgetExceeded()).isFalse();
    }

    @Test
    void shouldEnforceOwnershipAndNotFound() {
        AppUser owner = createUser("Real Owner");
        AppUser other = createUser("Other User");
        Trip trip = createTrip(owner.getId(), null, new BigDecimal("1000000.00"));

        assertThatThrownBy(() -> itineraryQueryService.getItinerary(trip.getId(), other.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> itineraryQueryService.getItinerary(Long.MAX_VALUE, owner.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
