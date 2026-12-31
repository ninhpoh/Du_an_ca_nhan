package com.backend.itinerary.service;

import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.entity.ItineraryVersion;
import com.backend.itinerary.repository.ItineraryVersionRepository;
import com.backend.place.entity.Place;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Serializes itinerary snapshots and persists {@link ItineraryVersion} audit records (BR-009).
 */
@Service
public class ItineraryVersionService {

    private final ItineraryVersionRepository itineraryVersionRepository;
    private final ObjectMapper objectMapper;

    public ItineraryVersionService(
            ItineraryVersionRepository itineraryVersionRepository,
            ObjectMapper objectMapper
    ) {
        this.itineraryVersionRepository = itineraryVersionRepository;
        this.objectMapper = objectMapper;
    }

    public ItineraryVersion recordVersion(
            Itinerary itinerary,
            List<ItineraryDay> sortedDays,
            Map<Long, List<Activity>> sortedActivitiesByDayId,
            Map<Long, Place> placesById,
            Long userId,
            String changeSummary
    ) {
        List<Map<String, Object>> snapshotDays = new ArrayList<>(sortedDays.size());
        for (ItineraryDay day : sortedDays) {
            List<Activity> dayActivities = sortedActivitiesByDayId.getOrDefault(day.getId(), List.of());
            List<Map<String, Object>> snapshotActivities = new ArrayList<>(dayActivities.size());
            for (Activity activity : dayActivities) {
                Place place = activity.getPlaceId() == null ? null : placesById.get(activity.getPlaceId());
                boolean isVerified = place != null && Boolean.TRUE.equals(place.getIsVerified());

                Map<String, Object> snapshotActivity = new LinkedHashMap<>();
                snapshotActivity.put("id", activity.getId());
                snapshotActivity.put("placeId", activity.getPlaceId());
                snapshotActivity.put("isVerified", isVerified);
                snapshotActivity.put("title", activity.getTitle());
                snapshotActivity.put("description", activity.getDescription());
                snapshotActivity.put("startTime", activity.getStartTime() == null ? null : activity.getStartTime().toString());
                snapshotActivity.put("endTime", activity.getEndTime() == null ? null : activity.getEndTime().toString());
                snapshotActivity.put("estimatedCost", activity.getEstimatedCost());
                snapshotActivity.put("notes", activity.getNotes());
                snapshotActivity.put("status", activity.getStatus());
                snapshotActivities.add(snapshotActivity);
            }

            Map<String, Object> snapshotDay = new LinkedHashMap<>();
            snapshotDay.put("id", day.getId());
            snapshotDay.put("dayNumber", day.getDayNumber());
            snapshotDay.put("date", day.getDate() == null ? null : day.getDate().toString());
            snapshotDay.put("summary", day.getSummary());
            snapshotDay.put("activities", snapshotActivities);
            snapshotDays.add(snapshotDay);
        }

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("days", snapshotDays);

        ItineraryVersion version = new ItineraryVersion();
        version.setItineraryId(itinerary.getId());
        version.setVersionNumber(itinerary.getCurrentVersion());
        version.setSnapshot(objectMapper.writeValueAsString(snapshot));
        version.setChangeSummary(changeSummary);
        version.setCreatedBy(userId);
        return itineraryVersionRepository.save(version);
    }
}
