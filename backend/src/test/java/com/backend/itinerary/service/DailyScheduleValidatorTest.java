package com.backend.itinerary.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.backend.ai.dto.AiItineraryPayload;
import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ScheduleConflictException;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.service.DailyScheduleValidator.ActivityTimeSlot;
import com.backend.trip.entity.Trip;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DailyScheduleValidatorTest {

    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private DailyScheduleValidator validator;
    private DailyScheduleBuilder builder;

    @BeforeEach
    void setUp() {
        validator = new DailyScheduleValidator();
        builder = new DailyScheduleBuilder(validator);
    }

    private Trip trip(LocalDate startDate, LocalDate endDate) {
        Trip trip = new Trip();
        trip.setId(10L);
        trip.setUserId(1L);
        trip.setName("Chuyến đi Đà Nẵng");
        trip.setStartDate(startDate);
        trip.setEndDate(endDate);
        trip.setBudget(new BigDecimal("3000000.00"));
        trip.setCurrency("VND");
        trip.setNumberOfPeople(2);
        trip.setStatus("DRAFT");
        return trip;
    }

    private AiItineraryPayload.AiActivity aiActivity(String title, String start, String end) {
        return new AiItineraryPayload.AiActivity(
                title,
                "Mô tả " + title,
                "Đà Nẵng",
                16.0678,
                108.2208,
                LocalTime.parse(start),
                LocalTime.parse(end),
                new BigDecimal("100000"),
                null
        );
    }

    @Test
    void shouldBuildSingleDayForOneDayTrip() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        Trip singleDayTrip = trip(date, date);
        List<AiItineraryPayload.AiDay> aiDays = List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        date,
                        "Khám phá Đà Nẵng trong ngày",
                        List.of(
                                aiActivity("Dạo biển Mỹ Khê", "16:00", "17:30"),
                                aiActivity("Ăn sáng mì Quảng", "08:00", "09:00")
                        )
                )
        );

        List<ItineraryDay> days = builder.buildDays(singleDayTrip, aiDays);

        assertThat(days).hasSize(1);
        assertThat(days.getFirst().getDayNumber()).isEqualTo(1);
        assertThat(days.getFirst().getDate()).isEqualTo(date);
        assertThat(days.getFirst().getSummary()).isEqualTo("Khám phá Đà Nẵng trong ngày");
    }

    @Test
    void shouldBuildEmptyDaysMatchingTripRangeWhenAiDaysOmitted() {
        Trip threeDayTrip = trip(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 22));

        List<ItineraryDay> days = builder.buildDays(threeDayTrip, List.of());

        assertThat(days).hasSize(3);
        assertThat(days).extracting(ItineraryDay::getDayNumber).containsExactly(1, 2, 3);
        assertThat(days).extracting(ItineraryDay::getDate).containsExactly(
                LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 22)
        );
    }

    @Test
    void shouldPassWhenSlotsTouchAtBoundaryAndReturnSortedByStartTime() {
        LocalDate dayDate = LocalDate.of(2026, 12, 20);
        List<ActivityTimeSlot> slots = List.of(
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 20, 11, 0),
                        LocalDateTime.of(2026, 12, 20, 12, 0),
                        "Tham quan Bảo tàng"
                ),
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 20, 10, 0),
                        LocalDateTime.of(2026, 12, 20, 11, 0),
                        "Cà phê sáng"
                )
        );

        List<ActivityTimeSlot> validated = validator.validateDayActivities(dayDate, slots);

        assertThat(validated).hasSize(2);
        assertThat(validated.get(0).startTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 10, 0));
        assertThat(validated.get(1).startTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 11, 0));
    }

    @Test
    void shouldThrowScheduleConflictExceptionWhenSlotsOverlap() {
        LocalDate dayDate = LocalDate.of(2026, 12, 20);
        List<ActivityTimeSlot> slots = List.of(
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 20, 10, 0),
                        LocalDateTime.of(2026, 12, 20, 11, 30)
                ),
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 20, 11, 0),
                        LocalDateTime.of(2026, 12, 20, 12, 0)
                )
        );

        assertThatThrownBy(() -> validator.validateDayActivities(dayDate, slots))
                .isInstanceOf(ScheduleConflictException.class)
                .hasMessageContaining("BR-006");
    }

    @Test
    void shouldThrowValidationErrorWhenEndTimeIsNotAfterStartTime() {
        LocalDate dayDate = LocalDate.of(2026, 12, 20);
        List<ActivityTimeSlot> equalTimes = List.of(
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 20, 10, 0),
                        LocalDateTime.of(2026, 12, 20, 10, 0)
                )
        );
        List<ActivityTimeSlot> reversedTimes = List.of(
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 20, 11, 0),
                        LocalDateTime.of(2026, 12, 20, 10, 0)
                )
        );

        assertThatThrownBy(() -> validator.validateDayActivities(dayDate, equalTimes))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-005");

        assertThatThrownBy(() -> validator.validateDayActivities(dayDate, reversedTimes))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-005");
    }

    @Test
    void shouldThrowValidationErrorWhenActivityIsOnWrongDateOrCrossesMidnight() {
        LocalDate dayDate = LocalDate.of(2026, 12, 20);
        List<ActivityTimeSlot> wrongDate = List.of(
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 21, 9, 0),
                        LocalDateTime.of(2026, 12, 21, 10, 0)
                )
        );
        List<ActivityTimeSlot> crossMidnight = List.of(
                ActivityTimeSlot.of(
                        LocalDateTime.of(2026, 12, 20, 23, 0),
                        LocalDateTime.of(2026, 12, 21, 1, 0)
                )
        );

        assertThatThrownBy(() -> validator.validateDayActivities(dayDate, wrongDate))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-004");

        assertThatThrownBy(() -> validator.validateDayActivities(dayDate, crossMidnight))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-004");
    }

    @Test
    void shouldNormalizeInstantToTripTimezoneBeforeValidatingDate() {
        // 2026-12-20T18:00:00Z is 2026-12-21 01:00 in Asia/Ho_Chi_Minh (UTC+7)
        Instant startUtc = Instant.parse("2026-12-20T18:00:00Z");
        Instant endUtc = Instant.parse("2026-12-20T19:30:00Z");
        ActivityTimeSlot slot = ActivityTimeSlot.of(startUtc, endUtc, VIETNAM_ZONE);

        List<ActivityTimeSlot> validated = validator.validateDayActivities(
                LocalDate.of(2026, 12, 21),
                List.of(slot)
        );
        assertThat(validated).hasSize(1);
        assertThat(validated.getFirst().startTime()).isEqualTo(LocalDateTime.of(2026, 12, 21, 1, 0));

        assertThatThrownBy(() -> validator.validateDayActivities(
                LocalDate.of(2026, 12, 20),
                List.of(slot)
        ))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("BR-004");
    }

    @Test
    void shouldThrowAiSchemaValidationExceptionErr006WhenBuilderReceivesOverlappingAiActivities() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        Trip singleDayTrip = trip(date, date);
        List<AiItineraryPayload.AiDay> aiDays = List.of(
                new AiItineraryPayload.AiDay(
                        1,
                        date,
                        "Ngày trùng giờ",
                        List.of(
                                aiActivity("Hoạt động 1", "09:00", "10:30"),
                                aiActivity("Hoạt động 2", "10:00", "11:00")
                        )
                )
        );

        assertThatThrownBy(() -> builder.buildDays(singleDayTrip, aiDays))
                .isInstanceOf(AiSchemaValidationException.class)
                .satisfies(ex -> {
                    AiSchemaValidationException schemaEx = (AiSchemaValidationException) ex;
                    assertThat(schemaEx.getErrorCode()).isEqualTo("ERR-006");
                    assertThat(schemaEx.getDetails()).anyMatch(issue -> issue.issue().contains("BR-006"));
                });
    }

    @Test
    void shouldSortActivitiesAscendingByStartTime() {
        List<AiItineraryPayload.AiActivity> sorted = builder.sortActivities(List.of(
                aiActivity("Tối dạo phố", "19:30", "21:00"),
                aiActivity("Ăn sáng", "08:00", "09:00"),
                aiActivity("Ăn trưa", "12:00", "13:00")
        ));

        assertThat(sorted).extracting(AiItineraryPayload.AiActivity::title)
                .containsExactly("Ăn sáng", "Ăn trưa", "Tối dạo phố");
    }
}
