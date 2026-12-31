package com.backend.itinerary.service;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.itinerary.dto.ActivityUpsertRequest;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.dto.ReorderActivitiesRequest;
import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.itinerary.service.DailyScheduleValidator.ActivityTimeSlot;
import com.backend.place.entity.Place;
import com.backend.place.repository.PlaceRepository;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Handles manual add, update, delete, and reorder operations on itinerary activities
 * with BR-004..009, BR-013, BR-015 enforcement and atomic version snapshots.
 */
@Service
public class ManualActivityService {

    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";
    private static final String ACTIVITY_STATUS_PLANNED = "PLANNED";
    private static final String LOCATION_PREFIX = "Địa điểm:";
    private static final String CHANGE_ADD = "Manual add activity";
    private static final String CHANGE_UPDATE = "Manual update activity";
    private static final String CHANGE_DELETE = "Manual delete activity";
    private static final String CHANGE_REORDER = "Manual reorder activities";

    private final TripRepository tripRepository;
    private final ItineraryRepository itineraryRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final ActivityRepository activityRepository;
    private final PlaceRepository placeRepository;
    private final DailyScheduleValidator dailyScheduleValidator;
    private final ItineraryVersionService itineraryVersionService;

    public ManualActivityService(
            TripRepository tripRepository,
            ItineraryRepository itineraryRepository,
            ItineraryDayRepository itineraryDayRepository,
            ActivityRepository activityRepository,
            PlaceRepository placeRepository,
            DailyScheduleValidator dailyScheduleValidator,
            ItineraryVersionService itineraryVersionService
    ) {
        this.tripRepository = tripRepository;
        this.itineraryRepository = itineraryRepository;
        this.itineraryDayRepository = itineraryDayRepository;
        this.activityRepository = activityRepository;
        this.placeRepository = placeRepository;
        this.dailyScheduleValidator = dailyScheduleValidator;
        this.itineraryVersionService = itineraryVersionService;
    }

    @Transactional
    public ItineraryResponseDto addActivity(
            Long tripId,
            Long dayId,
            Long userId,
            ActivityUpsertRequest request
    ) {
        Trip trip = loadOwnedTripForUpdate(tripId, userId);
        Itinerary itinerary = loadItinerary(tripId);
        ItineraryDay day = loadOwnedDay(dayId, itinerary.getId());
        validateDayInTripRange(trip, day);

        BigDecimal normalizedCost = normalizeAndValidateCost(request.estimatedCost());
        LocalDate dayDate = day.getDate();
        LocalDateTime candidateStart = dayDate.atTime(request.startTime());
        LocalDateTime candidateEnd = dayDate.atTime(request.endTime());

        List<Activity> existing = activityRepository.findByItineraryDayIdOrderByStartTimeAsc(dayId);
        validateSlotsWithCandidate(dayDate, existing, null, candidateStart, candidateEnd, request.title());

        Long resolvedPlaceId = resolvePlaceIdForAdd(request.placeId());

        Activity activity = new Activity();
        activity.setItineraryDayId(dayId);
        activity.setPlaceId(resolvedPlaceId);
        activity.setTitle(request.title().trim());
        activity.setDescription(trimToNull(request.description()));
        activity.setStartTime(candidateStart);
        activity.setEndTime(candidateEnd);
        activity.setEstimatedCost(normalizedCost);
        activity.setNotes(buildNotes(request.location(), request.notes()));
        activity.setStatus(ACTIVITY_STATUS_PLANNED);
        activityRepository.save(activity);

        return finalizeMutation(trip, itinerary, userId, CHANGE_ADD + ": " + activity.getTitle());
    }

    @Transactional
    public ItineraryResponseDto updateActivity(
            Long tripId,
            Long activityId,
            Long userId,
            ActivityUpsertRequest request
    ) {
        Trip trip = loadOwnedTripForUpdate(tripId, userId);
        Itinerary itinerary = loadItinerary(tripId);
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hoạt động"));
        ItineraryDay day = loadOwnedDay(activity.getItineraryDayId(), itinerary.getId());
        validateDayInTripRange(trip, day);

        BigDecimal normalizedCost = normalizeAndValidateCost(request.estimatedCost());
        LocalDate dayDate = day.getDate();
        LocalDateTime candidateStart = dayDate.atTime(request.startTime());
        LocalDateTime candidateEnd = dayDate.atTime(request.endTime());

        List<Activity> existing = activityRepository.findByItineraryDayIdOrderByStartTimeAsc(day.getId());
        validateSlotsWithCandidate(dayDate, existing, activityId, candidateStart, candidateEnd, request.title());

        Long resolvedPlaceId = resolvePlaceIdForUpdate(activity.getPlaceId(), request.placeId(), request.location());

        activity.setPlaceId(resolvedPlaceId);
        activity.setTitle(request.title().trim());
        activity.setDescription(trimToNull(request.description()));
        activity.setStartTime(candidateStart);
        activity.setEndTime(candidateEnd);
        activity.setEstimatedCost(normalizedCost);
        activity.setNotes(buildNotes(request.location(), request.notes()));
        activityRepository.save(activity);

        return finalizeMutation(trip, itinerary, userId, CHANGE_UPDATE + ": " + activity.getTitle());
    }

    @Transactional
    public ItineraryResponseDto deleteActivity(
            Long tripId,
            Long activityId,
            Long userId
    ) {
        Trip trip = loadOwnedTripForUpdate(tripId, userId);
        Itinerary itinerary = loadItinerary(tripId);
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hoạt động"));
        loadOwnedDay(activity.getItineraryDayId(), itinerary.getId());

        String deletedTitle = activity.getTitle();
        activityRepository.delete(activity);

        return finalizeMutation(trip, itinerary, userId, CHANGE_DELETE + ": " + deletedTitle);
    }

    @Transactional
    public ItineraryResponseDto reorderActivities(
            Long tripId,
            Long dayId,
            Long userId,
            ReorderActivitiesRequest request
    ) {
        Trip trip = loadOwnedTripForUpdate(tripId, userId);
        Itinerary itinerary = loadItinerary(tripId);
        ItineraryDay day = loadOwnedDay(dayId, itinerary.getId());
        validateDayInTripRange(trip, day);

        List<Long> orderedIds = request == null ? null : request.orderedActivityIds();
        if (orderedIds == null || orderedIds.isEmpty()) {
            throw new BusinessValidationException(
                    "orderedActivityIds",
                    "Danh sách thứ tự hoạt động không được để trống"
            );
        }

        List<Activity> dayActivities = activityRepository.findByItineraryDayIdOrderByStartTimeAsc(dayId);
        Map<Long, Activity> byId = new HashMap<>(dayActivities.size());
        for (Activity activity : dayActivities) {
            byId.put(activity.getId(), activity);
        }

        Set<Long> seen = new HashSet<>();
        for (Long id : orderedIds) {
            if (id == null) {
                throw new BusinessValidationException("orderedActivityIds", "ID hoạt động không được để trống");
            }
            if (!seen.add(id)) {
                throw new BusinessValidationException(
                        "orderedActivityIds",
                        "Danh sách thứ tự hoạt động chứa ID bị trùng lặp"
                );
            }
            if (!byId.containsKey(id)) {
                throw new ResourceNotFoundException("Hoạt động không thuộc ngày lịch trình này");
            }
        }
        if (orderedIds.size() != dayActivities.size()) {
            throw new BusinessValidationException(
                    "orderedActivityIds",
                    "Danh sách thứ tự hoạt động phải chứa đầy đủ tất cả hoạt động trong ngày"
            );
        }

        List<ActivityTimeSlot> sortedSlots = dayActivities.stream()
                .map(a -> ActivityTimeSlot.of(a.getStartTime(), a.getEndTime(), a.getTitle()))
                .sorted(Comparator.comparing(ActivityTimeSlot::startTime)
                        .thenComparing(ActivityTimeSlot::endTime))
                .toList();
        dailyScheduleValidator.validateDayActivities(day.getDate(), sortedSlots);

        List<Activity> updated = new ArrayList<>(orderedIds.size());
        for (int i = 0; i < orderedIds.size(); i++) {
            Activity activity = byId.get(orderedIds.get(i));
            ActivityTimeSlot slot = sortedSlots.get(i);
            activity.setStartTime(slot.startTime());
            activity.setEndTime(slot.endTime());
            updated.add(activity);
        }
        activityRepository.saveAll(updated);

        return finalizeMutation(trip, itinerary, userId, CHANGE_REORDER + " (Ngày " + day.getDayNumber() + ")");
    }

    private ItineraryResponseDto finalizeMutation(
            Trip trip,
            Itinerary itinerary,
            Long userId,
            String changeSummary
    ) {
        List<ItineraryDay> days = new ArrayList<>(
                itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(itinerary.getId())
        );
        days.sort(Comparator.comparing(
                ItineraryDay::getDayNumber,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));

        Map<Long, List<Activity>> sortedActivitiesByDayId = new HashMap<>();
        Set<Long> placeIds = new HashSet<>();

        if (!days.isEmpty()) {
            List<Long> dayIds = days.stream().map(ItineraryDay::getId).toList();
            List<Activity> allActivities =
                    activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(dayIds);
            for (Activity activity : allActivities) {
                sortedActivitiesByDayId
                        .computeIfAbsent(activity.getItineraryDayId(), ignored -> new ArrayList<>())
                        .add(activity);
                if (activity.getPlaceId() != null) {
                    placeIds.add(activity.getPlaceId());
                }
            }
            for (List<Activity> list : sortedActivitiesByDayId.values()) {
                list.sort(Comparator
                        .comparing(
                                (Activity a) -> a.getStartTime() == null ? null : a.getStartTime().toLocalTime(),
                                Comparator.nullsLast(Comparator.naturalOrder())
                        )
                        .thenComparing(Activity::getId, Comparator.nullsLast(Comparator.naturalOrder())));
            }
        }

        Map<Long, Place> placesById = new HashMap<>();
        if (!placeIds.isEmpty()) {
            for (Place place : placeRepository.findAllById(placeIds)) {
                placesById.put(place.getId(), place);
            }
        }

        BigDecimal totalEstimatedCost = BigDecimal.ZERO;
        List<ItineraryResponseDto.DayResponse> dayResponses = new ArrayList<>(days.size());

        for (ItineraryDay day : days) {
            List<Activity> dayActivities = sortedActivitiesByDayId.getOrDefault(day.getId(), List.of());
            List<ItineraryResponseDto.ActivityResponse> activityResponses = new ArrayList<>(dayActivities.size());

            for (Activity activity : dayActivities) {
                BigDecimal cost = normalizeCost(activity.getEstimatedCost());
                totalEstimatedCost = totalEstimatedCost.add(cost);

                Place place = activity.getPlaceId() == null ? null : placesById.get(activity.getPlaceId());
                String location = resolveLocation(place, activity.getNotes());
                Double latitude = place != null && place.getLatitude() != null
                        ? place.getLatitude().doubleValue()
                        : null;
                Double longitude = place != null && place.getLongitude() != null
                        ? place.getLongitude().doubleValue()
                        : null;
                boolean isVerified = place != null && Boolean.TRUE.equals(place.getIsVerified());
                LocalTime startTime = activity.getStartTime() == null ? null : activity.getStartTime().toLocalTime();
                LocalTime endTime = activity.getEndTime() == null ? null : activity.getEndTime().toLocalTime();

                activityResponses.add(new ItineraryResponseDto.ActivityResponse(
                        activity.getId(),
                        activity.getTitle(),
                        activity.getDescription(),
                        location,
                        latitude,
                        longitude,
                        startTime,
                        endTime,
                        cost,
                        true,
                        activity.getNotes(),
                        activity.getStatus(),
                        activity.getPlaceId(),
                        isVerified
                ));
            }

            dayResponses.add(new ItineraryResponseDto.DayResponse(
                    day.getId(),
                    day.getDayNumber(),
                    day.getDate(),
                    day.getSummary(),
                    activityResponses
            ));
        }

        totalEstimatedCost = totalEstimatedCost.setScale(2, RoundingMode.HALF_UP);
        int nextVersion = (itinerary.getCurrentVersion() == null ? 0 : itinerary.getCurrentVersion()) + 1;
        itinerary.setTotalEstimatedCost(totalEstimatedCost);
        itinerary.setCurrentVersion(nextVersion);
        itineraryRepository.save(itinerary);

        itineraryVersionService.recordVersion(
                itinerary,
                days,
                sortedActivitiesByDayId,
                placesById,
                userId,
                changeSummary
        );

        boolean budgetExceeded = trip.getBudget() != null
                && totalEstimatedCost.compareTo(trip.getBudget()) > 0;

        return new ItineraryResponseDto(
                itinerary.getId(),
                trip.getId(),
                true,
                nextVersion,
                nextVersion,
                itinerary.getStatus(),
                totalEstimatedCost,
                trip.getBudget(),
                trip.getCurrency(),
                budgetExceeded,
                true,
                DEFAULT_TIMEZONE,
                dayResponses
        );
    }

    private Trip loadOwnedTripForUpdate(Long tripId, Long userId) {
        Trip trip = tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến đi"));
        if (!trip.getUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền chỉnh sửa lịch trình của chuyến đi này");
        }
        return trip;
    }

    private Itinerary loadItinerary(Long tripId) {
        return itineraryRepository.findByTripId(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch trình của chuyến đi"));
    }

    private ItineraryDay loadOwnedDay(Long dayId, Long expectedItineraryId) {
        ItineraryDay day = itineraryDayRepository.findById(dayId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ngày trong lịch trình"));
        if (!expectedItineraryId.equals(day.getItineraryId())) {
            throw new ResourceNotFoundException("Không tìm thấy ngày trong lịch trình của chuyến đi");
        }
        return day;
    }

    private void validateDayInTripRange(Trip trip, ItineraryDay day) {
        LocalDate dayDate = day.getDate();
        if (dayDate == null) {
            throw new BusinessValidationException("date", "BR-004: Ngày lịch trình không được để trống");
        }
        if ((trip.getStartDate() != null && dayDate.isBefore(trip.getStartDate()))
                || (trip.getEndDate() != null && dayDate.isAfter(trip.getEndDate()))) {
            throw new BusinessValidationException(
                    "date",
                    "BR-004: Ngày hoạt động phải nằm trong khoảng thời gian chuyến đi"
            );
        }
    }

    private void validateSlotsWithCandidate(
            LocalDate dayDate,
            List<Activity> existing,
            Long excludedActivityId,
            LocalDateTime candidateStart,
            LocalDateTime candidateEnd,
            String title
    ) {
        List<ActivityTimeSlot> slots = new ArrayList<>(existing.size() + 1);
        for (Activity activity : existing) {
            if (excludedActivityId != null && excludedActivityId.equals(activity.getId())) {
                continue;
            }
            slots.add(ActivityTimeSlot.of(activity.getStartTime(), activity.getEndTime(), activity.getTitle()));
        }
        slots.add(ActivityTimeSlot.of(candidateStart, candidateEnd, title));
        dailyScheduleValidator.validateDayActivities(dayDate, slots);
    }

    private Long resolvePlaceIdForAdd(Long requestedPlaceId) {
        if (requestedPlaceId == null) {
            return null;
        }
        placeRepository.findById(requestedPlaceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy địa điểm"));
        return requestedPlaceId;
    }

    private Long resolvePlaceIdForUpdate(Long currentPlaceId, Long requestedPlaceId, String requestedLocation) {
        if (requestedPlaceId != null) {
            placeRepository.findById(requestedPlaceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy địa điểm"));
            return requestedPlaceId;
        }
        if (currentPlaceId == null) {
            return null;
        }
        Place existingPlace = placeRepository.findById(currentPlaceId).orElse(null);
        if (existingPlace == null) {
            return null;
        }
        return matchesPlaceLocation(existingPlace, requestedLocation) ? currentPlaceId : null;
    }

    private boolean matchesPlaceLocation(Place place, String requestedLocation) {
        String trimmed = trimToNull(requestedLocation);
        if (trimmed == null) {
            return false;
        }
        if (StringUtils.hasText(place.getAddress()) && trimmed.equalsIgnoreCase(place.getAddress().trim())) {
            return true;
        }
        return StringUtils.hasText(place.getName()) && trimmed.equalsIgnoreCase(place.getName().trim());
    }

    private BigDecimal normalizeAndValidateCost(BigDecimal cost) {
        if (cost == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (cost.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException(
                    "estimatedCost",
                    "Chi phí ước tính phải lớn hơn hoặc bằng 0"
            );
        }
        return cost.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal normalizeCost(BigDecimal cost) {
        if (cost == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return cost.setScale(2, RoundingMode.HALF_UP);
    }

    private String buildNotes(String location, String notes) {
        String cleanLocation = trimToNull(location);
        String cleanNotes = trimToNull(notes);
        if (cleanLocation == null) {
            return cleanNotes;
        }
        String locationPart = "Địa điểm: " + cleanLocation;
        return cleanNotes == null ? locationPart : locationPart + " | " + cleanNotes;
    }

    private String resolveLocation(Place place, String notes) {
        if (place != null) {
            if (StringUtils.hasText(place.getAddress())) {
                return place.getAddress().trim();
            }
            if (StringUtils.hasText(place.getName())) {
                return place.getName().trim();
            }
        }
        if (!StringUtils.hasText(notes)) {
            return null;
        }
        String trimmed = notes.trim();
        if (!trimmed.startsWith(LOCATION_PREFIX)) {
            return null;
        }
        String afterPrefix = trimmed.substring(LOCATION_PREFIX.length());
        int pipeIndex = afterPrefix.indexOf('|');
        String locationPart = pipeIndex >= 0 ? afterPrefix.substring(0, pipeIndex) : afterPrefix;
        String cleaned = locationPart.trim();
        return StringUtils.hasText(cleaned) ? cleaned : null;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
