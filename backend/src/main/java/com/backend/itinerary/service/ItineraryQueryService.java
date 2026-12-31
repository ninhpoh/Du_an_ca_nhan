package com.backend.itinerary.service;

import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ItineraryQueryService {

    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";
    private static final String LOCATION_PREFIX = "Địa điểm:";

    private final TripRepository tripRepository;
    private final ItineraryRepository itineraryRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final ActivityRepository activityRepository;
    private final PlaceRepository placeRepository;

    public ItineraryQueryService(
            TripRepository tripRepository,
            ItineraryRepository itineraryRepository,
            ItineraryDayRepository itineraryDayRepository,
            ActivityRepository activityRepository,
            PlaceRepository placeRepository
    ) {
        this.tripRepository = tripRepository;
        this.itineraryRepository = itineraryRepository;
        this.itineraryDayRepository = itineraryDayRepository;
        this.activityRepository = activityRepository;
        this.placeRepository = placeRepository;
    }

    @Transactional(readOnly = true)
    public ItineraryResponseDto getItinerary(Long tripId, Long userId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến đi"));
        if (!trip.getUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền xem lịch trình của chuyến đi này");
        }

        Optional<Itinerary> itineraryOpt = itineraryRepository.findByTripId(tripId);
        if (itineraryOpt.isEmpty()) {
            return new ItineraryResponseDto(
                    null,
                    trip.getId(),
                    false,
                    null,
                    null,
                    null,
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    trip.getBudget(),
                    trip.getCurrency(),
                    false,
                    true,
                    DEFAULT_TIMEZONE,
                    List.of()
            );
        }

        Itinerary itinerary = itineraryOpt.get();
        List<ItineraryDay> days = new ArrayList<>(
                itineraryDayRepository.findByItineraryIdOrderByDayNumberAsc(itinerary.getId())
        );
        days.sort(Comparator.comparing(
                ItineraryDay::getDayNumber,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));

        if (days.isEmpty()) {
            return new ItineraryResponseDto(
                    itinerary.getId(),
                    trip.getId(),
                    true,
                    itinerary.getCurrentVersion(),
                    itinerary.getCurrentVersion(),
                    itinerary.getStatus(),
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    trip.getBudget(),
                    trip.getCurrency(),
                    false,
                    true,
                    DEFAULT_TIMEZONE,
                    List.of()
            );
        }

        List<Long> dayIds = days.stream().map(ItineraryDay::getId).toList();
        List<Activity> allActivities =
                activityRepository.findByItineraryDayIdInOrderByStartTimeAscIdAsc(dayIds);

        Map<Long, List<Activity>> activitiesByDayId = new HashMap<>();
        Set<Long> placeIds = new HashSet<>();
        for (Activity activity : allActivities) {
            activitiesByDayId
                    .computeIfAbsent(activity.getItineraryDayId(), ignored -> new ArrayList<>())
                    .add(activity);
            if (activity.getPlaceId() != null) {
                placeIds.add(activity.getPlaceId());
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
            List<Activity> dayActivities = new ArrayList<>(
                    activitiesByDayId.getOrDefault(day.getId(), List.of())
            );
            dayActivities.sort(Comparator
                    .comparing(
                            (Activity a) -> a.getStartTime() == null ? null : a.getStartTime().toLocalTime(),
                            Comparator.nullsLast(Comparator.naturalOrder())
                    )
                    .thenComparing(Activity::getId, Comparator.nullsLast(Comparator.naturalOrder())));

            List<ItineraryResponseDto.ActivityResponse> activityResponses =
                    new ArrayList<>(dayActivities.size());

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
        boolean budgetExceeded = trip.getBudget() != null
                && totalEstimatedCost.compareTo(trip.getBudget()) > 0;

        return new ItineraryResponseDto(
                itinerary.getId(),
                trip.getId(),
                true,
                itinerary.getCurrentVersion(),
                itinerary.getCurrentVersion(),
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

    private BigDecimal normalizeCost(BigDecimal cost) {
        if (cost == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return cost.setScale(2, RoundingMode.HALF_UP);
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
        return extractLocationFromNotes(notes);
    }

    private String extractLocationFromNotes(String notes) {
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
}
