package com.backend.itinerary.service;

import com.backend.ai.dto.AiItineraryPayload;
import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.ApiErrorResponse;
import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ScheduleConflictException;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.service.DailyScheduleValidator.ActivityTimeSlot;
import com.backend.trip.entity.Trip;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Partitions a trip date range into 1..N {@link ItineraryDay} entities (including 1-day trips)
 * and validates/sorts AI-generated daily activities in the trip timezone (BR-004..006, BR-013).
 */
@Component
public class DailyScheduleBuilder {

    private final DailyScheduleValidator dailyScheduleValidator;

    public DailyScheduleBuilder(DailyScheduleValidator dailyScheduleValidator) {
        this.dailyScheduleValidator = dailyScheduleValidator;
    }

    public List<ItineraryDay> buildDays(Trip trip, List<AiItineraryPayload.AiDay> aiDays) {
        return buildDays(trip, DailyScheduleValidator.DEFAULT_TRIP_ZONE, aiDays);
    }

    public List<ItineraryDay> buildDays(Trip trip, ZoneId tripZone, List<AiItineraryPayload.AiDay> aiDays) {
        if (trip == null || trip.getStartDate() == null || trip.getEndDate() == null) {
            throw new BusinessValidationException("trip", "Chuyến đi thiếu thông tin ngày");
        }
        if (trip.getEndDate().isBefore(trip.getStartDate())) {
            throw new BusinessValidationException(
                    "endDate",
                    "BR-001: Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu"
            );
        }

        ZoneId effectiveZone = tripZone != null ? tripZone : DailyScheduleValidator.DEFAULT_TRIP_ZONE;
        long expectedDaysLong = ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()) + 1;
        int expectedDays = Math.toIntExact(expectedDaysLong);

        if (aiDays == null || aiDays.isEmpty()) {
            return buildEmptyDays(trip.getStartDate(), expectedDays);
        }

        List<ApiErrorResponse.FieldIssue> issues = new ArrayList<>();
        if (aiDays.size() != expectedDays) {
            issues.add(new ApiErrorResponse.FieldIssue(
                    "days",
                    "Số ngày lịch trình phải bằng " + expectedDays + " ngày của chuyến đi"
            ));
            throw new AiSchemaValidationException("AI trả dữ liệu sai cấu trúc", issues);
        }

        List<ItineraryDay> builtDays = new ArrayList<>(expectedDays);
        for (int index = 0; index < expectedDays; index++) {
            AiItineraryPayload.AiDay aiDay = aiDays.get(index);
            String dayPath = "days[" + index + "]";
            if (aiDay == null) {
                issues.add(new ApiErrorResponse.FieldIssue(dayPath, "Ngày không được để trống"));
                continue;
            }

            int expectedDayNumber = index + 1;
            LocalDate expectedDate = trip.getStartDate().plusDays(index);

            if (aiDay.dayNumber() == null || aiDay.dayNumber() != expectedDayNumber) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        dayPath + ".dayNumber",
                        "dayNumber phải là " + expectedDayNumber
                ));
            }
            if (aiDay.date() == null
                    || !aiDay.date().equals(expectedDate)
                    || aiDay.date().isBefore(trip.getStartDate())
                    || aiDay.date().isAfter(trip.getEndDate())) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        dayPath + ".date",
                        "BR-004: Ngày hoạt động phải nằm trong khoảng thời gian chuyến đi"
                ));
            }

            validateAiDayActivities(aiDay, expectedDate, effectiveZone, dayPath, issues);

            ItineraryDay day = new ItineraryDay();
            day.setDayNumber(expectedDayNumber);
            day.setDate(expectedDate);
            day.setSummary(aiDay.summary());
            builtDays.add(day);
        }

        if (!issues.isEmpty()) {
            throw new AiSchemaValidationException("AI trả dữ liệu sai cấu trúc", issues);
        }

        return List.copyOf(builtDays);
    }

    /**
     * Returns a copy of {@code activities} sorted ascending by {@code startTime} (and {@code endTime} on ties).
     */
    public List<AiItineraryPayload.AiActivity> sortActivities(List<AiItineraryPayload.AiActivity> activities) {
        if (activities == null || activities.isEmpty()) {
            return List.of();
        }
        return activities.stream()
                .sorted(Comparator.comparing(
                        AiItineraryPayload.AiActivity::startTime,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).thenComparing(
                        AiItineraryPayload.AiActivity::endTime,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();
    }

    private List<ItineraryDay> buildEmptyDays(LocalDate startDate, int expectedDays) {
        List<ItineraryDay> days = new ArrayList<>(expectedDays);
        for (int index = 0; index < expectedDays; index++) {
            ItineraryDay day = new ItineraryDay();
            day.setDayNumber(index + 1);
            day.setDate(startDate.plusDays(index));
            day.setSummary(null);
            days.add(day);
        }
        return List.copyOf(days);
    }

    private void validateAiDayActivities(
            AiItineraryPayload.AiDay aiDay,
            LocalDate expectedDate,
            ZoneId tripZone,
            String dayPath,
            List<ApiErrorResponse.FieldIssue> issues
    ) {
        List<AiItineraryPayload.AiActivity> activities = aiDay.activities();
        if (activities == null || activities.isEmpty()) {
            return;
        }

        LocalDate activityDate = aiDay.date() != null ? aiDay.date() : expectedDate;
        List<ActivityTimeSlot> slots = new ArrayList<>(activities.size());
        for (int activityIndex = 0; activityIndex < activities.size(); activityIndex++) {
            AiItineraryPayload.AiActivity activity = activities.get(activityIndex);
            String activityPath = dayPath + ".activities[" + activityIndex + "]";
            if (activity == null || activity.startTime() == null || activity.endTime() == null) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        activityPath + ".startTime",
                        "Thiếu thời gian bắt đầu hoặc kết thúc"
                ));
                continue;
            }
            // Use the trip-timezone anchor date when projecting LocalTime to LocalDateTime (BR-013).
            slots.add(ActivityTimeSlot.of(
                    activityDate.atTime(activity.startTime()).atZone(tripZone).toLocalDateTime(),
                    activityDate.atTime(activity.endTime()).atZone(tripZone).toLocalDateTime(),
                    activity.title()
            ));
        }

        if (slots.size() != activities.size()) {
            return;
        }

        try {
            dailyScheduleValidator.validateDayActivities(expectedDate, slots);
        } catch (ScheduleConflictException ex) {
            issues.add(new ApiErrorResponse.FieldIssue(dayPath + ".activities", ex.getMessage()));
        } catch (BusinessValidationException ex) {
            issues.add(new ApiErrorResponse.FieldIssue(dayPath + "." + ex.getField(), ex.getMessage()));
        }
    }
}
