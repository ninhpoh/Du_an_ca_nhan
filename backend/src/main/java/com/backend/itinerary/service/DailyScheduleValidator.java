package com.backend.itinerary.service;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ScheduleConflictException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Validates daily activity schedules against BR-004 (date bounds), BR-005
 * (endTime &gt; startTime), BR-006 (no overlapping time slots), and BR-013 (trip timezone).
 */
@Component
public class DailyScheduleValidator {

    public static final ZoneId DEFAULT_TRIP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    /**
     * Resolves a trip timezone string to a {@link ZoneId}, defaulting to {@link #DEFAULT_TRIP_ZONE}.
     */
    public ZoneId resolveZoneId(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return DEFAULT_TRIP_ZONE;
        }
        try {
            return ZoneId.of(timezone.trim());
        } catch (DateTimeException ex) {
            throw new BusinessValidationException("timezone", "BR-013: Múi giờ chuyến đi không hợp lệ");
        }
    }

    /**
     * Validates all activity slots for a single itinerary day and returns them sorted ascending by startTime.
     */
    public List<ActivityTimeSlot> validateDayActivities(LocalDate dayDate, List<ActivityTimeSlot> slots) {
        if (dayDate == null) {
            throw new BusinessValidationException("date", "BR-004: Ngày lịch trình không được để trống");
        }
        if (slots == null || slots.isEmpty()) {
            return List.of();
        }

        List<ActivityTimeSlot> normalized = new ArrayList<>(slots.size());
        for (ActivityTimeSlot slot : slots) {
            if (slot == null || slot.startTime() == null || slot.endTime() == null) {
                throw new BusinessValidationException(
                        "startTime",
                        "Thiếu thời gian bắt đầu hoặc kết thúc của hoạt động"
                );
            }
            if (!slot.startTime().toLocalDate().equals(dayDate)
                    || !slot.endTime().toLocalDate().equals(dayDate)) {
                throw new BusinessValidationException(
                        "startTime",
                        "BR-004: Thời gian hoạt động phải nằm trong ngày " + dayDate
                );
            }
            if (!slot.endTime().isAfter(slot.startTime())) {
                throw new BusinessValidationException(
                        "endTime",
                        "BR-005: Thời gian kết thúc hoạt động phải sau thời gian bắt đầu"
                );
            }
            normalized.add(slot);
        }

        normalized.sort(Comparator.comparing(ActivityTimeSlot::startTime)
                .thenComparing(ActivityTimeSlot::endTime));

        ActivityTimeSlot latestEnding = normalized.getFirst();
        for (int i = 1; i < normalized.size(); i++) {
            ActivityTimeSlot current = normalized.get(i);
            // Boundary touch (current.start == latestEnding.end) is valid; strict overlap is rejected.
            if (current.startTime().isBefore(latestEnding.endTime())) {
                throw new ScheduleConflictException(
                        "startTime",
                        "BR-006: Thời gian hoạt động bị trùng lặp trong ngày " + dayDate
                );
            }
            if (current.endTime().isAfter(latestEnding.endTime())) {
                latestEnding = current;
            }
        }

        return List.copyOf(normalized);
    }

    /**
     * Converts zoned timestamps to the trip timezone before validating against {@code dayDate} (BR-013).
     */
    public List<ActivityTimeSlot> validateDayZonedActivities(
            LocalDate dayDate,
            ZoneId tripZone,
            List<ZonedActivityTimeSlot> slots
    ) {
        ZoneId effectiveZone = tripZone != null ? tripZone : DEFAULT_TRIP_ZONE;
        if (slots == null || slots.isEmpty()) {
            return validateDayActivities(dayDate, List.of());
        }
        List<ActivityTimeSlot> localSlots = slots.stream()
                .map(slot -> slot == null
                        ? null
                        : ActivityTimeSlot.of(slot.startTime(), slot.endTime(), effectiveZone, slot.label()))
                .toList();
        return validateDayActivities(dayDate, localSlots);
    }

    public record ActivityTimeSlot(LocalDateTime startTime, LocalDateTime endTime, String label) {

        public static ActivityTimeSlot of(LocalDateTime startTime, LocalDateTime endTime) {
            return new ActivityTimeSlot(startTime, endTime, null);
        }

        public static ActivityTimeSlot of(LocalDateTime startTime, LocalDateTime endTime, String label) {
            return new ActivityTimeSlot(startTime, endTime, label);
        }

        public static ActivityTimeSlot of(Instant startTime, Instant endTime, ZoneId tripZone) {
            return of(startTime, endTime, tripZone, null);
        }

        public static ActivityTimeSlot of(Instant startTime, Instant endTime, ZoneId tripZone, String label) {
            ZoneId zone = tripZone != null ? tripZone : DEFAULT_TRIP_ZONE;
            LocalDateTime localStart = startTime == null ? null : LocalDateTime.ofInstant(startTime, zone);
            LocalDateTime localEnd = endTime == null ? null : LocalDateTime.ofInstant(endTime, zone);
            return new ActivityTimeSlot(localStart, localEnd, label);
        }

        public static ActivityTimeSlot of(ZonedDateTime startTime, ZonedDateTime endTime, ZoneId tripZone, String label) {
            ZoneId zone = tripZone != null ? tripZone : DEFAULT_TRIP_ZONE;
            LocalDateTime localStart = startTime == null
                    ? null
                    : startTime.withZoneSameInstant(zone).toLocalDateTime();
            LocalDateTime localEnd = endTime == null
                    ? null
                    : endTime.withZoneSameInstant(zone).toLocalDateTime();
            return new ActivityTimeSlot(localStart, localEnd, label);
        }
    }

    public record ZonedActivityTimeSlot(ZonedDateTime startTime, ZonedDateTime endTime, String label) {
    }
}
