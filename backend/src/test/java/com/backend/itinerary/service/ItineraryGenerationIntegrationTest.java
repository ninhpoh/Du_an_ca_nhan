package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.backend.ai.client.AiItineraryClient;
import com.backend.ai.dto.AiItineraryPayload;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.itinerary.dto.ConfirmItineraryRequest;
import com.backend.itinerary.dto.GenerateItineraryRequest;
import com.backend.itinerary.dto.ItineraryPreviewDto;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.entity.ItineraryVersion;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.itinerary.repository.ItineraryVersionRepository;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.place.entity.Place;
import com.backend.place.repository.PlaceRepository;
import com.backend.place.service.PlaceVerificationService;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import com.backend.user.entity.AppUser;
import com.backend.user.repository.AppUserRepository;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

/**
 * Real H2 (MODE=MySQL) + Flyway integration tests for transactional confirm,
 * unique-key flush ordering (uq_itinerary_day_number), and rollback atomicity.
 * Intentionally NOT annotated with @Transactional so real commits and rollbacks occur.
 */
@SpringBootTest
@ActiveProfiles("test")
class ItineraryGenerationIntegrationTest {

    @Autowired
    private ItineraryGenerationService itineraryGenerationService;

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
    private DestinationRepository destinationRepository;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AiItineraryClient aiItineraryClient;

    @MockitoBean
    private PlaceVerificationService placeVerificationService;

    @MockitoBean
    private StadiaGeocodingClient stadiaGeocodingClient;

    @MockitoSpyBean
    private ItineraryVersionRepository itineraryVersionRepository;

    private final List<Long> createdTripIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdDestinationIds = new ArrayList<>();

    @AfterEach
    void tearDown() {
        for (Long tripId : createdTripIds) {
            jdbcTemplate.update("DELETE FROM trip WHERE id = ?", tripId);
        }
        for (Long destinationId : createdDestinationIds) {
            jdbcTemplate.update("DELETE FROM destination WHERE id = ?", destinationId);
        }
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM app_user WHERE id = ?", userId);
        }
        createdTripIds.clear();
        createdDestinationIds.clear();
        createdUserIds.clear();
    }

    private AppUser createUser() {
        AppUser user = new AppUser();
        user.setFullName("IT Traveler");
        user.setEmail("it-" + UUID.randomUUID() + "@example.com");
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setStatus("ACTIVE");
        AppUser saved = appUserRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private Trip createTrip(Long userId, LocalDate startDate, LocalDate endDate) {
        Trip trip = new Trip();
        trip.setUserId(userId);
        trip.setDestinationId(null);
        trip.setName("Đà Nẵng IT");
        trip.setOrigin("Hà Nội");
        trip.setStartDate(startDate);
        trip.setEndDate(endDate);
        trip.setBudget(new BigDecimal("5000000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setTravelStyle("Khám phá");
        trip.setStatus("DRAFT");
        Trip saved = tripRepository.saveAndFlush(trip);
        createdTripIds.add(saved.getId());
        return saved;
    }

    private AiItineraryPayload.AiActivity activity(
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
                16.0678,
                108.2208,
                LocalTime.parse(start),
                LocalTime.parse(end),
                new BigDecimal(cost),
                null
        );
    }

    private AiItineraryPayload twoDayPayloadV1() {
        return new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        LocalDate.of(2026, 12, 20),
                        "V1 Ngày 1",
                        List.of(
                                activity("Ăn sáng mì Quảng V1", "Quán Bà Mua", "08:00", "09:00", "300000"),
                                activity("Dạo biển Mỹ Khê V1", "Bãi biển Mỹ Khê", "16:00", "17:30", "0")
                        )
                ),
                new AiItineraryPayload.AiDay(
                        2,
                        LocalDate.of(2026, 12, 21),
                        "V1 Ngày 2",
                        List.of(
                                activity("Chùa Linh Ứng V1", "Bán đảo Sơn Trà", "08:00", "10:00", "200000")
                        )
                )
        ));
    }

    private AiItineraryPayload twoDayPayloadV2() {
        return new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        LocalDate.of(2026, 12, 20),
                        "V2 Ngày 1 mới",
                        List.of(
                                activity("Bánh xèo Bà Dưỡng V2", "Hẻm Hoàng Diệu", "11:00", "12:30", "400000")
                        )
                ),
                new AiItineraryPayload.AiDay(
                        2,
                        LocalDate.of(2026, 12, 21),
                        "V2 Ngày 2 mới",
                        List.of(
                                activity("Ngũ Hành Sơn V2", "Hòa Hải", "08:30", "11:00", "350000"),
                                activity("Cầu Rồng V2", "Sông Hàn", "20:00", "21:30", "150000")
                        )
                )
        ));
    }

    private List<VersionRow> queryVersions(Long itineraryId) {
        return jdbcTemplate.query(
                "SELECT version_number, snapshot, change_summary, created_by "
                        + "FROM itinerary_version WHERE itinerary_id = ? ORDER BY version_number ASC",
                (rs, rowNum) -> new VersionRow(
                        rs.getInt("version_number"),
                        rs.getString("snapshot"),
                        rs.getString("change_summary"),
                        rs.getLong("created_by")
                ),
                itineraryId
        );
    }

    private long countTable(String tableName) {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tableName, Long.class);
        return count == null ? 0L : count;
    }

    @Test
    void shouldPersistItineraryDaysActivitiesAndVersionForNewTrip() {
        AppUser user = createUser();
        Trip trip = createTrip(user.getId(), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21));

        ItineraryResponseDto response = itineraryGenerationService.confirmGeneratedItinerary(
                trip.getId(),
                user.getId(),
                new ConfirmItineraryRequest(twoDayPayloadV1())
        );

        Itinerary savedItinerary = itineraryRepository.findByTripId(trip.getId()).orElseThrow();
        assertThat(savedItinerary.getId()).isEqualTo(response.itineraryId());
        assertThat(savedItinerary.getCurrentVersion()).isEqualTo(1);
        assertThat(savedItinerary.getStatus()).isEqualTo("ACTIVE");
        assertThat(savedItinerary.getTotalEstimatedCost()).isEqualByComparingTo(new BigDecimal("500000.00"));

        List<ItineraryDay> days = itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(savedItinerary.getId());
        assertThat(days).hasSize(2);
        assertThat(days).extracting(ItineraryDay::getDayNumber).containsExactly(1, 2);

        List<Activity> day1Activities = activityRepository.findByItineraryDayIdOrderByStartTimeAsc(days.get(0).getId());
        List<Activity> day2Activities = activityRepository.findByItineraryDayIdOrderByStartTimeAsc(days.get(1).getId());
        assertThat(day1Activities).extracting(Activity::getTitle)
                .containsExactly("Ăn sáng mì Quảng V1", "Dạo biển Mỹ Khê V1");
        assertThat(day2Activities).extracting(Activity::getTitle)
                .containsExactly("Chùa Linh Ứng V1");

        List<VersionRow> versions = queryVersions(savedItinerary.getId());
        assertThat(versions).hasSize(1);
        VersionRow v1 = versions.getFirst();
        assertThat(v1.versionNumber()).isEqualTo(1);
        assertThat(v1.changeSummary()).isEqualTo("AI generated itinerary");
        assertThat(v1.createdBy()).isEqualTo(user.getId());

        SnapshotPayload snapshot = objectMapper.readValue(v1.snapshot(), SnapshotPayload.class);
        assertThat(snapshot.days()).hasSize(2);
        assertThat(snapshot.days().get(0).activities())
                .extracting(SnapshotActivity::title)
                .containsExactly("Ăn sáng mì Quảng V1", "Dạo biển Mỹ Khê V1");
        assertThat(snapshot.days().get(1).activities())
                .extracting(SnapshotActivity::title)
                .containsExactly("Chùa Linh Ứng V1");
    }

    @Test
    void shouldIncrementVersionAndReplaceDaysWithoutUniqueKeyViolationWhenReconfirming() {
        AppUser user = createUser();
        Trip trip = createTrip(user.getId(), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21));

        ItineraryResponseDto firstResponse = itineraryGenerationService.confirmGeneratedItinerary(
                trip.getId(),
                user.getId(),
                new ConfirmItineraryRequest(twoDayPayloadV1())
        );
        List<Long> oldDayIds = firstResponse.days().stream().map(ItineraryResponseDto.DayResponse::id).toList();
        List<Long> oldActivityIds = firstResponse.days().stream()
                .flatMap(d -> d.activities().stream())
                .map(ItineraryResponseDto.ActivityResponse::id)
                .toList();

        ItineraryResponseDto secondResponse = itineraryGenerationService.confirmGeneratedItinerary(
                trip.getId(),
                user.getId(),
                new ConfirmItineraryRequest(twoDayPayloadV2())
        );

        assertThat(secondResponse.itineraryId()).isEqualTo(firstResponse.itineraryId());
        assertThat(secondResponse.versionNumber()).isEqualTo(2);
        assertThat(secondResponse.totalEstimatedCost()).isEqualByComparingTo(new BigDecimal("900000.00"));

        Itinerary savedItinerary = itineraryRepository.findByTripId(trip.getId()).orElseThrow();
        assertThat(savedItinerary.getCurrentVersion()).isEqualTo(2);
        assertThat(savedItinerary.getTotalEstimatedCost()).isEqualByComparingTo(new BigDecimal("900000.00"));

        List<ItineraryDay> newDays = itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(savedItinerary.getId());
        assertThat(newDays).hasSize(2);
        assertThat(newDays).extracting(ItineraryDay::getSummary).containsExactly("V2 Ngày 1 mới", "V2 Ngày 2 mới");
        assertThat(newDays).extracting(ItineraryDay::getId).doesNotContainAnyElementsOf(oldDayIds);

        List<Activity> allCurrentActivities = newDays.stream()
                .flatMap(d -> activityRepository.findByItineraryDayIdOrderByStartTimeAsc(d.getId()).stream())
                .toList();
        assertThat(allCurrentActivities).extracting(Activity::getTitle)
                .containsExactly("Bánh xèo Bà Dưỡng V2", "Ngũ Hành Sơn V2", "Cầu Rồng V2");
        assertThat(allCurrentActivities).extracting(Activity::getId).doesNotContainAnyElementsOf(oldActivityIds);

        for (Long oldActivityId : oldActivityIds) {
            Long remaining = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM activity WHERE id = ?",
                    Long.class,
                    oldActivityId
            );
            assertThat(remaining).isZero();
        }

        List<VersionRow> versions = queryVersions(savedItinerary.getId());
        assertThat(versions).hasSize(2);
        assertThat(versions).extracting(VersionRow::versionNumber).containsExactly(1, 2);
        SnapshotPayload v1Snapshot = objectMapper.readValue(versions.get(0).snapshot(), SnapshotPayload.class);
        SnapshotPayload v2Snapshot = objectMapper.readValue(versions.get(1).snapshot(), SnapshotPayload.class);
        assertThat(v1Snapshot.days()).hasSize(2);
        assertThat(v2Snapshot.days()).hasSize(2);
        assertThat(v1Snapshot.days().get(0).activities())
                .extracting(SnapshotActivity::title)
                .containsExactly("Ăn sáng mì Quảng V1", "Dạo biển Mỹ Khê V1");
        assertThat(v2Snapshot.days().get(0).activities())
                .extracting(SnapshotActivity::title)
                .containsExactly("Bánh xèo Bà Dưỡng V2");
    }

    @Test
    void shouldPersistSingleDayTripEndToEnd() {
        AppUser user = createUser();
        LocalDate singleDate = LocalDate.of(2026, 12, 25);
        Trip trip = createTrip(user.getId(), singleDate, singleDate);
        AiItineraryPayload singleDayPayload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        singleDate,
                        "Một ngày Đà Nẵng",
                        List.of(
                                activity("Bảo tàng Chăm", "Đường 2 Tháng 9", "09:00", "11:00", "120000"),
                                activity("Cầu Tình Yêu", "Sông Hàn", "17:00", "18:30", "0")
                        )
                )
        ));

        ItineraryResponseDto response = itineraryGenerationService.confirmGeneratedItinerary(
                trip.getId(),
                user.getId(),
                new ConfirmItineraryRequest(singleDayPayload)
        );

        assertThat(response.versionNumber()).isEqualTo(1);
        assertThat(response.days()).hasSize(1);
        assertThat(response.days().getFirst().date()).isEqualTo(singleDate);

        List<ItineraryDay> days = itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(response.itineraryId());
        assertThat(days).hasSize(1);
        assertThat(activityRepository.findByItineraryDayIdOrderByStartTimeAsc(days.getFirst().getId())).hasSize(2);
        assertThat(queryVersions(response.itineraryId())).hasSize(1);
    }

    @Test
    void shouldRollbackAllTablesWhenVersionSaveFailsMidConfirm() {
        AppUser user = createUser();
        Trip trip = createTrip(user.getId(), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21));

        long itineraryBefore = countTable("itinerary");
        long daysBefore = countTable("itinerary_day");
        long activitiesBefore = countTable("activity");
        long versionsBefore = countTable("itinerary_version");

        doThrow(new RuntimeException("Simulated itinerary_version save failure"))
                .when(itineraryVersionRepository)
                .save(any(ItineraryVersion.class));

        assertThatThrownBy(() -> itineraryGenerationService.confirmGeneratedItinerary(
                trip.getId(),
                user.getId(),
                new ConfirmItineraryRequest(twoDayPayloadV1())
        ))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Simulated itinerary_version save failure");

        Long tripItineraryCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM itinerary WHERE trip_id = ?",
                Long.class,
                trip.getId()
        );
        assertThat(tripItineraryCount).isZero();
        assertThat(countTable("itinerary")).isEqualTo(itineraryBefore);
        assertThat(countTable("itinerary_day")).isEqualTo(daysBefore);
        assertThat(countTable("activity")).isEqualTo(activitiesBefore);
        assertThat(countTable("itinerary_version")).isEqualTo(versionsBefore);
    }

    @Test
    void shouldNotHoldActiveTransactionDuringAiGenerationCall() {
        AppUser user = createUser();
        Trip trip = createTrip(user.getId(), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21));

        AtomicBoolean txActiveDuringAiCall = new AtomicBoolean(true);
        when(aiItineraryClient.generateItinerary(any())).thenAnswer(invocation -> {
            txActiveDuringAiCall.set(TransactionSynchronizationManager.isActualTransactionActive());
            return twoDayPayloadV1();
        });

        ItineraryPreviewDto preview = itineraryGenerationService.generatePreview(
                trip.getId(),
                user.getId(),
                new GenerateItineraryRequest(false, true, null)
        );

        assertThat(preview.tripId()).isEqualTo(trip.getId());
        assertThat(txActiveDuringAiCall.get()).isFalse();
    }

    @Test
    void shouldSerializeConcurrentConfirmsUsingTripRowLock() throws Exception {
        AppUser user = createUser();
        Trip trip = createTrip(user.getId(), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<ItineraryResponseDto> future1 = executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to start concurrent confirm 1");
                }
                return itineraryGenerationService.confirmGeneratedItinerary(
                        trip.getId(),
                        user.getId(),
                        new ConfirmItineraryRequest(twoDayPayloadV1())
                );
            });
            Future<ItineraryResponseDto> future2 = executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to start concurrent confirm 2");
                }
                return itineraryGenerationService.confirmGeneratedItinerary(
                        trip.getId(),
                        user.getId(),
                        new ConfirmItineraryRequest(twoDayPayloadV2())
                );
            });

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            ItineraryResponseDto r1 = future1.get(15, TimeUnit.SECONDS);
            ItineraryResponseDto r2 = future2.get(15, TimeUnit.SECONDS);

            assertThat(r1.itineraryId()).isEqualTo(r2.itineraryId());
            assertThat(List.of(r1.versionNumber(), r2.versionNumber())).containsExactlyInAnyOrder(1, 2);

            Itinerary savedItinerary = itineraryRepository.findByTripId(trip.getId()).orElseThrow();
            assertThat(savedItinerary.getCurrentVersion()).isEqualTo(2);

            List<VersionRow> versions = queryVersions(savedItinerary.getId());
            assertThat(versions).hasSize(2);
            assertThat(versions).extracting(VersionRow::versionNumber).containsExactly(1, 2);
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void shouldPersistAndDeduplicatePlacesWithVerifiedFlagsWhenConfirmingWithDestination() {
        AppUser user = createUser();
        Destination destination = new Destination();
        destination.setName("Đà Nẵng FR020 IT");
        destination.setCountry("Việt Nam");
        destination = destinationRepository.saveAndFlush(destination);
        createdDestinationIds.add(destination.getId());

        Trip trip = createTrip(user.getId(), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 20));
        trip.setDestinationId(destination.getId());
        trip = tripRepository.saveAndFlush(trip);

        when(placeVerificationService.verifyPlace(any(), any()))
                .thenAnswer(invocation -> {
                    var vp = invocation.getArgument(0, com.backend.place.model.VerifiablePlace.class);
                    boolean match = "Cầu Rồng".equalsIgnoreCase(vp.getName());
                    vp.setVerified(match);
                    return match;
                });
        when(stadiaGeocodingClient.search("Cầu Rồng, Đà Nẵng FR020 IT")).thenReturn(List.of(
                new PlaceSearchResultDto("Cầu Rồng", "Cầu Rồng, Hải Châu, Đà Nẵng", 16.0612, 108.2275)
        ));

        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        LocalDate.of(2026, 12, 20),
                        "Ngày 1",
                        List.of(
                                activity("Ngắm Cầu Rồng", "Cầu Rồng", "08:00", "09:00", "0"),
                                activity("Ăn trưa quán lạ", "Quán Ảo", "12:00", "13:00", "200000"),
                                activity("Ngắm lại Cầu Rồng", "cầu rồng", "19:00", "20:00", "0")
                        )
                )
        ));

        ItineraryResponseDto response = itineraryGenerationService.confirmGeneratedItinerary(
                trip.getId(),
                user.getId(),
                new ConfirmItineraryRequest(payload)
        );

        List<ItineraryResponseDto.ActivityResponse> activities = response.days().getFirst().activities();
        assertThat(activities).hasSize(3);
        assertThat(activities.get(0).placeId()).isNotNull();
        assertThat(activities.get(0).isVerified()).isTrue();
        assertThat(activities.get(1).placeId()).isNotNull();
        assertThat(activities.get(1).isVerified()).isFalse();
        assertThat(activities.get(2).placeId()).isEqualTo(activities.get(0).placeId());
        assertThat(activities.get(2).isVerified()).isTrue();

        List<Place> persistedPlaces = placeRepository
                .findByDestinationIdOrderByIsVerifiedDescNameAsc(destination.getId());
        assertThat(persistedPlaces).hasSize(2);
        assertThat(persistedPlaces).extracting(Place::getName).containsExactly("Cầu Rồng", "Quán Ảo");
        assertThat(persistedPlaces).extracting(Place::getIsVerified).containsExactly(true, false);
    }

    @Test
    void shouldNotHoldActiveTransactionDuringPlaceVerificationInConfirm() {
        AppUser user = createUser();
        Destination destination = new Destination();
        destination.setName("Đà Nẵng NoTx IT");
        destination.setCountry("Việt Nam");
        destination = destinationRepository.saveAndFlush(destination);
        createdDestinationIds.add(destination.getId());

        Trip trip = createTrip(user.getId(), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 20));
        trip.setDestinationId(destination.getId());
        trip = tripRepository.saveAndFlush(trip);

        AtomicBoolean txActiveDuringVerify = new AtomicBoolean(true);
        when(placeVerificationService.verifyPlace(any(), any())).thenAnswer(invocation -> {
            txActiveDuringVerify.set(TransactionSynchronizationManager.isActualTransactionActive());
            return false;
        });

        AiItineraryPayload payload = new AiItineraryPayload(List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        LocalDate.of(2026, 12, 20),
                        "Ngày 1",
                        List.of(activity("Ngắm Cầu Rồng", "Cầu Rồng", "08:00", "09:00", "0"))
                )
        ));

        itineraryGenerationService.confirmGeneratedItinerary(
                trip.getId(),
                user.getId(),
                new ConfirmItineraryRequest(payload)
        );

        assertThat(txActiveDuringVerify.get()).isFalse();
    }

    private record VersionRow(int versionNumber, String snapshot, String changeSummary, long createdBy) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SnapshotPayload(List<SnapshotDay> days) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SnapshotDay(int dayNumber, List<SnapshotActivity> activities) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SnapshotActivity(String title) {
    }
}
