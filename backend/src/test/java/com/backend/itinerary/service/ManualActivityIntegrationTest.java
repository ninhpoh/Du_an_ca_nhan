package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.backend.common.exception.ScheduleConflictException;
import com.backend.itinerary.dto.ActivityUpsertRequest;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.dto.ReorderActivitiesRequest;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.entity.ItineraryVersion;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.itinerary.repository.ItineraryVersionRepository;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import com.backend.user.entity.AppUser;
import com.backend.user.repository.AppUserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Real H2 (MODE=MySQL) + Flyway integration tests for manual activity CRUD,
 * slot reassignment reorder, cost recalculation (BR-007), and atomic version
 * rollback (BR-009). Intentionally NOT @Transactional on the class so real
 * commits and rollbacks are exercised.
 */
@SpringBootTest
@ActiveProfiles("test")
class ManualActivityIntegrationTest {

    @Autowired
    private ManualActivityService manualActivityService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private ItineraryRepository itineraryRepository;

    @Autowired
    private ItineraryDayRepository itineraryDayRepository;

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private ItineraryVersionRepository itineraryVersionRepository;

    private final List<Long> createdTripIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void tearDown() {
        for (Long tripId : createdTripIds) {
            jdbcTemplate.update("DELETE FROM trip WHERE id = ?", tripId);
        }
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM app_user WHERE id = ?", userId);
        }
        createdTripIds.clear();
        createdUserIds.clear();
    }

    private AppUser createUser() {
        AppUser user = new AppUser();
        user.setFullName("Manual Edit User");
        user.setEmail("manual-" + UUID.randomUUID() + "@example.com");
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setStatus("ACTIVE");
        AppUser saved = appUserRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private Trip createTrip(Long userId) {
        Trip trip = new Trip();
        trip.setUserId(userId);
        trip.setName("Đà Nẵng FR-043 IT");
        trip.setOrigin("Hà Nội");
        trip.setStartDate(LocalDate.of(2026, 12, 20));
        trip.setEndDate(LocalDate.of(2026, 12, 21));
        trip.setBudget(new BigDecimal("400000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setStatus("PLANNED");
        Trip saved = tripRepository.saveAndFlush(trip);
        createdTripIds.add(saved.getId());
        return saved;
    }

    private Itinerary createItinerary(Long tripId) {
        Itinerary itinerary = new Itinerary();
        itinerary.setTripId(tripId);
        itinerary.setCurrentVersion(1);
        itinerary.setStatus("ACTIVE");
        itinerary.setTotalEstimatedCost(BigDecimal.ZERO);
        return itineraryRepository.saveAndFlush(itinerary);
    }

    private ItineraryDay createDay(Long itineraryId, int dayNumber, LocalDate date) {
        ItineraryDay day = new ItineraryDay();
        day.setItineraryId(itineraryId);
        day.setDayNumber(dayNumber);
        day.setDate(date);
        day.setSummary("Ngày " + dayNumber);
        return itineraryDayRepository.saveAndFlush(day);
    }

    private List<Integer> queryVersionNumbers(Long itineraryId) {
        return jdbcTemplate.queryForList(
                "SELECT version_number FROM itinerary_version WHERE itinerary_id = ? ORDER BY version_number ASC",
                Integer.class,
                itineraryId
        );
    }

    @Test
    void shouldPersistAddUpdateReorderDeleteWithVersionsAndCosts() {
        AppUser user = createUser();
        Trip trip = createTrip(user.getId());
        Itinerary itinerary = createItinerary(trip.getId());
        ItineraryDay day1 = createDay(itinerary.getId(), 1, LocalDate.of(2026, 12, 20));

        ItineraryResponseDto afterAdd1 = manualActivityService.addActivity(
                trip.getId(), day1.getId(), user.getId(),
                new ActivityUpsertRequest(
                        "Ăn sáng", "Mì Quảng", "Quán Bà Mua", null,
                        LocalTime.of(8, 0), LocalTime.of(9, 0),
                        new BigDecimal("200000"), null
                )
        );
        Long id1 = afterAdd1.days().get(0).activities().get(0).id();
        assertThat(afterAdd1.currentVersion()).isEqualTo(2);
        assertThat(afterAdd1.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("200000.00"));
        assertThat(afterAdd1.budgetExceeded()).isFalse();

        ItineraryResponseDto afterAdd2 = manualActivityService.addActivity(
                trip.getId(), day1.getId(), user.getId(),
                new ActivityUpsertRequest(
                        "Bảo tàng Chăm", null, "Số 02 Đường 2/9", null,
                        LocalTime.of(10, 0), LocalTime.of(11, 30),
                        new BigDecimal("250000"), "Mua vé tại cổng"
                )
        );
        Long id2 = afterAdd2.days().get(0).activities().get(1).id();
        assertThat(afterAdd2.currentVersion()).isEqualTo(3);
        assertThat(afterAdd2.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("450000.00"));
        assertThat(afterAdd2.budgetExceeded()).isTrue();

        assertThatThrownBy(() -> manualActivityService.addActivity(
                trip.getId(), day1.getId(), user.getId(),
                new ActivityUpsertRequest(
                        "Trùng giờ", null, null, null,
                        LocalTime.of(8, 30), LocalTime.of(9, 30),
                        BigDecimal.ZERO, null
                )
        )).isInstanceOf(ScheduleConflictException.class);
        assertThat(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(day1.getId())).hasSize(2);

        ItineraryResponseDto afterUpdate = manualActivityService.updateActivity(
                trip.getId(), id1, user.getId(),
                new ActivityUpsertRequest(
                        "Ăn sáng (mới)", "Mì Quảng ếch", "Quán Bà Mua", null,
                        LocalTime.of(8, 15), LocalTime.of(9, 15),
                        new BigDecimal("180000"), "Cập nhật"
                )
        );
        assertThat(afterUpdate.currentVersion()).isEqualTo(4);
        assertThat(afterUpdate.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("430000.00"));

        ItineraryResponseDto afterReorder = manualActivityService.reorderActivities(
                trip.getId(), day1.getId(), user.getId(),
                new ReorderActivitiesRequest(List.of(id2, id1))
        );
        assertThat(afterReorder.currentVersion()).isEqualTo(5);
        assertThat(afterReorder.days().get(0).activities())
                .extracting(ItineraryResponseDto.ActivityResponse::id)
                .containsExactly(id2, id1);
        assertThat(afterReorder.days().get(0).activities().get(0).startTime())
                .isEqualTo(LocalTime.of(8, 15));

        ItineraryResponseDto afterDelete = manualActivityService.deleteActivity(
                trip.getId(), id2, user.getId()
        );
        assertThat(afterDelete.currentVersion()).isEqualTo(6);
        assertThat(afterDelete.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("180000.00"));
        assertThat(afterDelete.budgetExceeded()).isFalse();
        assertThat(queryVersionNumbers(itinerary.getId())).containsExactly(2, 3, 4, 5, 6);
    }

    @Test
    void shouldRollbackActivityAndItineraryWhenVersionSnapshotSaveFails() {
        AppUser user = createUser();
        Trip trip = createTrip(user.getId());
        Itinerary itinerary = createItinerary(trip.getId());
        ItineraryDay day1 = createDay(itinerary.getId(), 1, LocalDate.of(2026, 12, 20));

        doThrow(new RuntimeException("Simulated version save failure"))
                .when(itineraryVersionRepository)
                .save(any(ItineraryVersion.class));

        assertThatThrownBy(() -> manualActivityService.addActivity(
                trip.getId(), day1.getId(), user.getId(),
                new ActivityUpsertRequest(
                        "Should Rollback", null, null, null,
                        LocalTime.of(9, 0), LocalTime.of(10, 0),
                        new BigDecimal("150000"), null
                )
        )).isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Simulated version save failure");

        assertThat(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(day1.getId())).isEmpty();
        Itinerary reloaded = itineraryRepository.findById(itinerary.getId()).orElseThrow();
        assertThat(reloaded.getCurrentVersion()).isEqualTo(1);
        assertThat(reloaded.getTotalEstimatedCost()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(queryVersionNumbers(itinerary.getId())).isEmpty();
    }
}
