package com.backend.itinerary.service;

import com.backend.ai.dto.AiItineraryPayload;
import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.ApiErrorResponse;
import com.backend.trip.entity.Trip;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Validates the raw LLM payload against the strict schema (ERR-006) and the
 * business rules BR-004..BR-006 before anything is shown or persisted.
 */
@Component
public class AiPayloadValidator {

    private static final int MAX_ACTIVITY_TITLE_LENGTH = 200;

    public void validate(AiItineraryPayload payload, Trip trip) {
        List<ApiErrorResponse.FieldIssue> issues = new ArrayList<>();

        if (trip == null || trip.getStartDate() == null || trip.getEndDate() == null) {
            issues.add(new ApiErrorResponse.FieldIssue("trip", "Chuyến đi thiếu thông tin ngày"));
            throw new AiSchemaValidationException("AI trả dữ liệu sai cấu trúc", issues);
        }

        if (payload == null || payload.days() == null || payload.days().isEmpty()) {
            issues.add(new ApiErrorResponse.FieldIssue("days", "Danh sách ngày không được để trống"));
            throw new AiSchemaValidationException("AI trả dữ liệu sai cấu trúc", issues);
        }

        long expectedDays = ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()) + 1;
        if (payload.days().size() != expectedDays) {
            issues.add(new ApiErrorResponse.FieldIssue(
                    "days",
                    "Số ngày lịch trình phải bằng " + expectedDays + " ngày của chuyến đi"
            ));
        }

        for (int dayIndex = 0; dayIndex < payload.days().size(); dayIndex++) {
            AiItineraryPayload.AiDay day = payload.days().get(dayIndex);
            String dayPath = "days[" + dayIndex + "]";
            if (day == null) {
                issues.add(new ApiErrorResponse.FieldIssue(dayPath, "Ngày không được để trống"));
                continue;
            }

            int expectedDayNumber = dayIndex + 1;
            if (day.dayNumber() == null || day.dayNumber() != expectedDayNumber) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        dayPath + ".dayNumber",
                        "dayNumber phải là " + expectedDayNumber
                ));
            }

            LocalDate expectedDate = trip.getStartDate().plusDays(dayIndex);
            if (day.date() == null
                    || !day.date().equals(expectedDate)
                    || day.date().isBefore(trip.getStartDate())
                    || day.date().isAfter(trip.getEndDate())) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        dayPath + ".date",
                        "BR-004: Ngày hoạt động phải nằm trong khoảng thời gian chuyến đi"
                ));
            }

            if (day.activities() == null || day.activities().isEmpty()) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        dayPath + ".activities",
                        "Mỗi ngày phải có ít nhất một hoạt động"
                ));
                continue;
            }

            validateActivities(day.activities(), dayPath, issues);
        }

        if (!issues.isEmpty()) {
            throw new AiSchemaValidationException("AI trả dữ liệu sai cấu trúc", issues);
        }
    }

    private void validateActivities(
            List<AiItineraryPayload.AiActivity> activities,
            String dayPath,
            List<ApiErrorResponse.FieldIssue> issues
    ) {
        List<TimeInterval> intervals = new ArrayList<>();

        for (int activityIndex = 0; activityIndex < activities.size(); activityIndex++) {
            AiItineraryPayload.AiActivity activity = activities.get(activityIndex);
            String activityPath = dayPath + ".activities[" + activityIndex + "]";

            if (activity == null) {
                issues.add(new ApiErrorResponse.FieldIssue(activityPath, "Hoạt động không được để trống"));
                continue;
            }
            if (!StringUtils.hasText(activity.title())) {
                issues.add(new ApiErrorResponse.FieldIssue(activityPath + ".title", "Thiếu tiêu đề hoạt động"));
            } else if (activity.title().trim().length() > MAX_ACTIVITY_TITLE_LENGTH) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        activityPath + ".title",
                        "ERR-006: Tiêu đề hoạt động không được vượt quá " + MAX_ACTIVITY_TITLE_LENGTH + " ký tự"
                ));
            }
            BigDecimal estimatedCost = activity.estimatedCost();
            if (estimatedCost == null || estimatedCost.compareTo(BigDecimal.ZERO) < 0) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        activityPath + ".estimatedCost",
                        "Chi phí ước tính phải lớn hơn hoặc bằng 0"
                ));
            }
            LocalTime startTime = activity.startTime();
            LocalTime endTime = activity.endTime();
            if (startTime == null || endTime == null) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        activityPath + ".startTime",
                        "Thiếu thời gian bắt đầu hoặc kết thúc"
                ));
                continue;
            }
            if (!endTime.isAfter(startTime)) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        activityPath + ".endTime",
                        "BR-005: Thời gian kết thúc hoạt động phải sau thời gian bắt đầu"
                ));
                continue;
            }
            intervals.add(new TimeInterval(startTime, endTime, activityPath));
        }

        if (intervals.isEmpty()) {
            return;
        }
        intervals.sort(Comparator.comparing(TimeInterval::start));
        TimeInterval latestEnding = intervals.getFirst();
        for (int i = 1; i < intervals.size(); i++) {
            TimeInterval current = intervals.get(i);
            if (current.start().isBefore(latestEnding.end())) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        current.path() + ".startTime",
                        "BR-006: Các hoạt động không được trùng thời gian trong cùng ngày"
                ));
            }
            if (current.end().isAfter(latestEnding.end())) {
                latestEnding = current;
            }
        }
    }

    private record TimeInterval(LocalTime start, LocalTime end, String path) {
    }
}
