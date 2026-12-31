package com.backend.itinerary.service;

import com.backend.ai.client.AiItineraryClient;
import com.backend.ai.client.PromptTemplateLoader;
import com.backend.ai.dto.AiItineraryPayload;
import com.backend.ai.dto.AiTripContext;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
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
import com.backend.place.entity.Place;
import com.backend.place.model.VerifiablePlace;
import com.backend.place.service.PlacePersistenceService;
import com.backend.place.service.PlacePersistenceService.AiPlaceCandidate;
import com.backend.place.service.PlacePersistenceService.VerifiedPlaceCandidate;
import com.backend.place.service.PlaceVerificationService;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import com.backend.user.entity.UserPreference;
import com.backend.user.repository.UserPreferenceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import tools.jackson.databind.ObjectMapper;

@Service
public class ItineraryGenerationService {

    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";
    private static final String ITINERARY_STATUS_ACTIVE = "ACTIVE";
    private static final String ACTIVITY_STATUS_PLANNED = "PLANNED";
    private static final String CHANGE_SUMMARY_AI = "AI generated itinerary";

    private final TripRepository tripRepository;
    private final DestinationRepository destinationRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final AiItineraryClient aiItineraryClient;
    private final AiPayloadValidator aiPayloadValidator;
    private final PlaceVerificationService placeVerificationService;
    private final PlacePersistenceService placePersistenceService;
    private final ItineraryRepository itineraryRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final ActivityRepository activityRepository;
    private final ItineraryVersionRepository itineraryVersionRepository;
    private final DailyScheduleBuilder dailyScheduleBuilder;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public ItineraryGenerationService(
            TripRepository tripRepository,
            DestinationRepository destinationRepository,
            UserPreferenceRepository userPreferenceRepository,
            AiItineraryClient aiItineraryClient,
            AiPayloadValidator aiPayloadValidator,
            PlaceVerificationService placeVerificationService,
            ItineraryRepository itineraryRepository,
            ItineraryDayRepository itineraryDayRepository,
            ActivityRepository activityRepository,
            ItineraryVersionRepository itineraryVersionRepository,
            ObjectMapper objectMapper
    ) {
        this(
                tripRepository,
                destinationRepository,
                userPreferenceRepository,
                aiItineraryClient,
                aiPayloadValidator,
                placeVerificationService,
                new PlacePersistenceService(null, placeVerificationService, null),
                itineraryRepository,
                itineraryDayRepository,
                activityRepository,
                itineraryVersionRepository,
                new DailyScheduleBuilder(new DailyScheduleValidator()),
                objectMapper,
                null
        );
    }

    public ItineraryGenerationService(
            TripRepository tripRepository,
            DestinationRepository destinationRepository,
            UserPreferenceRepository userPreferenceRepository,
            AiItineraryClient aiItineraryClient,
            AiPayloadValidator aiPayloadValidator,
            PlaceVerificationService placeVerificationService,
            ItineraryRepository itineraryRepository,
            ItineraryDayRepository itineraryDayRepository,
            ActivityRepository activityRepository,
            ItineraryVersionRepository itineraryVersionRepository,
            DailyScheduleBuilder dailyScheduleBuilder,
            ObjectMapper objectMapper
    ) {
        this(
                tripRepository,
                destinationRepository,
                userPreferenceRepository,
                aiItineraryClient,
                aiPayloadValidator,
                placeVerificationService,
                new PlacePersistenceService(null, placeVerificationService, null),
                itineraryRepository,
                itineraryDayRepository,
                activityRepository,
                itineraryVersionRepository,
                dailyScheduleBuilder,
                objectMapper,
                null
        );
    }

    public ItineraryGenerationService(
            TripRepository tripRepository,
            DestinationRepository destinationRepository,
            UserPreferenceRepository userPreferenceRepository,
            AiItineraryClient aiItineraryClient,
            AiPayloadValidator aiPayloadValidator,
            PlaceVerificationService placeVerificationService,
            PlacePersistenceService placePersistenceService,
            ItineraryRepository itineraryRepository,
            ItineraryDayRepository itineraryDayRepository,
            ActivityRepository activityRepository,
            ItineraryVersionRepository itineraryVersionRepository,
            DailyScheduleBuilder dailyScheduleBuilder,
            ObjectMapper objectMapper
    ) {
        this(
                tripRepository,
                destinationRepository,
                userPreferenceRepository,
                aiItineraryClient,
                aiPayloadValidator,
                placeVerificationService,
                placePersistenceService,
                itineraryRepository,
                itineraryDayRepository,
                activityRepository,
                itineraryVersionRepository,
                dailyScheduleBuilder,
                objectMapper,
                null
        );
    }

    @Autowired
    public ItineraryGenerationService(
            TripRepository tripRepository,
            DestinationRepository destinationRepository,
            UserPreferenceRepository userPreferenceRepository,
            AiItineraryClient aiItineraryClient,
            AiPayloadValidator aiPayloadValidator,
            PlaceVerificationService placeVerificationService,
            PlacePersistenceService placePersistenceService,
            ItineraryRepository itineraryRepository,
            ItineraryDayRepository itineraryDayRepository,
            ActivityRepository activityRepository,
            ItineraryVersionRepository itineraryVersionRepository,
            DailyScheduleBuilder dailyScheduleBuilder,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager
    ) {
        this.tripRepository = tripRepository;
        this.destinationRepository = destinationRepository;
        this.userPreferenceRepository = userPreferenceRepository;
        this.aiItineraryClient = aiItineraryClient;
        this.aiPayloadValidator = aiPayloadValidator;
        this.placeVerificationService = placeVerificationService;
        this.placePersistenceService = placePersistenceService;
        this.itineraryRepository = itineraryRepository;
        this.itineraryDayRepository = itineraryDayRepository;
        this.activityRepository = activityRepository;
        this.itineraryVersionRepository = itineraryVersionRepository;
        this.dailyScheduleBuilder = dailyScheduleBuilder;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionManager == null
                ? null
                : new TransactionTemplate(transactionManager);
    }

    public ItineraryPreviewDto generatePreview(
            Long tripId,
            Long userId,
            GenerateItineraryRequest request
    ) {
        Trip trip = loadOwnedTrip(tripId, userId);
        String destinationName = resolveDestinationName(trip.getDestinationId());
        boolean hardBudget = request == null || request.hardBudget() == null || request.hardBudget();
        String additionalNotes = request == null
                ? ""
                : PromptTemplateLoader.sanitizeNotes(request.additionalNotes());

        Optional<UserPreference> userPreference = userPreferenceRepository.findByUser_Id(userId);
        String resolvedTravelStyle = StringUtils.hasText(trip.getTravelStyle())
                ? trip.getTravelStyle().trim()
                : userPreference.map(UserPreference::getTravelStyle)
                        .filter(StringUtils::hasText)
                        .map(String::trim)
                        .orElse(null);

        AiTripContext context = new AiTripContext(
                destinationName,
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getBudget(),
                trip.getCurrency(),
                trip.getNumberOfPeople(),
                resolvedTravelStyle,
                resolveInterests(userPreference),
                additionalNotes,
                hardBudget,
                DEFAULT_TIMEZONE
        );

        AiItineraryPayload payload = aiItineraryClient.generateItinerary(context);
        aiPayloadValidator.validate(payload, trip);

        List<ItineraryPreviewDto.PreviewDay> previewDays = new ArrayList<>();
        BigDecimal totalEstimatedCost = BigDecimal.ZERO;

        for (AiItineraryPayload.AiDay day : payload.days()) {
            List<ItineraryPreviewDto.PreviewActivity> previewActivities = new ArrayList<>();
            for (AiItineraryPayload.AiActivity activity : dailyScheduleBuilder.sortActivities(day.activities())) {
                boolean verified = verifyPlace(activity, destinationName);
                BigDecimal cost = normalizeCost(activity.estimatedCost());
                totalEstimatedCost = totalEstimatedCost.add(cost);
                previewActivities.add(new ItineraryPreviewDto.PreviewActivity(
                        activity.title(),
                        activity.description(),
                        activity.location(),
                        activity.latitude(),
                        activity.longitude(),
                        activity.startTime(),
                        activity.endTime(),
                        cost,
                        activity.notes(),
                        verified
                ));
            }
            previewDays.add(new ItineraryPreviewDto.PreviewDay(
                    day.dayNumber(),
                    day.date(),
                    day.summary(),
                    previewActivities
            ));
        }

        totalEstimatedCost = totalEstimatedCost.setScale(2, RoundingMode.HALF_UP);
        boolean budgetExceeded = trip.getBudget() != null
                && totalEstimatedCost.compareTo(trip.getBudget()) > 0;

        return new ItineraryPreviewDto(
                trip.getId(),
                totalEstimatedCost,
                trip.getCurrency(),
                true,
                budgetExceeded,
                hardBudget,
                previewDays
        );
    }

    public ItineraryResponseDto confirmGeneratedItinerary(
            Long tripId,
            Long userId,
            ConfirmItineraryRequest request
    ) {
        // Pre-validate and verify places outside any DB transaction or row lock
        // so external Stadia HTTP calls/retries never hold locks (ERR-007).
        Trip previewTrip = loadOwnedTrip(tripId, userId);
        AiItineraryPayload payload = request == null ? null : request.itinerary();
        aiPayloadValidator.validate(payload, previewTrip);

        String destinationName = resolveDestinationName(previewTrip.getDestinationId());
        Map<String, VerifiedPlaceCandidate> preVerifiedByKey = preVerifyPlaces(
                previewTrip.getDestinationId(),
                destinationName,
                payload
        );

        return executeInTransaction(() -> persistConfirmedItinerary(
                tripId,
                userId,
                payload,
                preVerifiedByKey
        ));
    }

    private ItineraryResponseDto persistConfirmedItinerary(
            Long tripId,
            Long userId,
            AiItineraryPayload payload,
            Map<String, VerifiedPlaceCandidate> preVerifiedByKey
    ) {
        Trip trip = loadOwnedTripForUpdate(tripId, userId);
        aiPayloadValidator.validate(payload, trip);

        BigDecimal totalEstimatedCost = BigDecimal.ZERO;
        for (AiItineraryPayload.AiDay day : payload.days()) {
            for (AiItineraryPayload.AiActivity activity : day.activities()) {
                totalEstimatedCost = totalEstimatedCost.add(normalizeCost(activity.estimatedCost()));
            }
        }
        totalEstimatedCost = totalEstimatedCost.setScale(2, RoundingMode.HALF_UP);

        Optional<Itinerary> existingItinerary = itineraryRepository.findByTripId(tripId);
        Itinerary itinerary;
        int versionNumber;
        if (existingItinerary.isPresent()) {
            itinerary = existingItinerary.get();
            // Remove old days first: activity rows cascade on delete, and the
            // (itinerary_id, day_number) unique key rejects overlapping inserts.
            itineraryDayRepository.deleteByItineraryId(itinerary.getId());
            // Flush immediately so Hibernate issues DELETE (and DB cascades activity deletes)
            // before inserting new days that reuse (itinerary_id, day_number).
            itineraryDayRepository.flush();
            int currentVersion = itinerary.getCurrentVersion() == null ? 0 : itinerary.getCurrentVersion();
            versionNumber = currentVersion + 1;
            itinerary.setCurrentVersion(versionNumber);
        } else {
            itinerary = new Itinerary();
            itinerary.setTripId(tripId);
            itinerary.setCurrentVersion(1);
            versionNumber = 1;
        }
        itinerary.setTotalEstimatedCost(totalEstimatedCost);
        itinerary.setStatus(ITINERARY_STATUS_ACTIVE);
        itinerary = itineraryRepository.save(itinerary);

        List<ItineraryDay> builtDays = dailyScheduleBuilder.buildDays(
                trip,
                ZoneId.of(DEFAULT_TIMEZONE),
                payload.days()
        );
        List<ItineraryResponseDto.DayResponse> dayResponses = new ArrayList<>();
        List<Map<String, Object>> snapshotDays = new ArrayList<>();

        for (int dayIndex = 0; dayIndex < payload.days().size(); dayIndex++) {
            AiItineraryPayload.AiDay day = payload.days().get(dayIndex);
            ItineraryDay itineraryDay = builtDays.get(dayIndex);
            itineraryDay.setItineraryId(itinerary.getId());
            ItineraryDay savedDay = itineraryDayRepository.save(itineraryDay);

            List<ItineraryResponseDto.ActivityResponse> activityResponses = new ArrayList<>();
            List<Map<String, Object>> snapshotActivities = new ArrayList<>();

            for (AiItineraryPayload.AiActivity activity : dailyScheduleBuilder.sortActivities(day.activities())) {
                LocalDateTime startTime = day.date().atTime(activity.startTime());
                LocalDateTime endTime = day.date().atTime(activity.endTime());
                BigDecimal normalizedCost = normalizeCost(activity.estimatedCost());

                Place resolvedPlace = persistPlaceForActivity(
                        trip.getDestinationId(),
                        activity,
                        preVerifiedByKey
                );
                Long placeId = resolvedPlace == null ? null : resolvedPlace.getId();
                boolean isVerified = resolvedPlace != null && Boolean.TRUE.equals(resolvedPlace.getIsVerified());

                Activity entity = new Activity();
                entity.setItineraryDayId(savedDay.getId());
                entity.setPlaceId(placeId);
                entity.setTitle(activity.title().trim());
                entity.setDescription(activity.description());
                entity.setStartTime(startTime);
                entity.setEndTime(endTime);
                entity.setEstimatedCost(normalizedCost);
                entity.setNotes(buildActivityNotes(activity));
                entity.setStatus(ACTIVITY_STATUS_PLANNED);
                Activity savedActivity = activityRepository.save(entity);

                String resolvedLocation = resolvedPlace != null && StringUtils.hasText(resolvedPlace.getAddress())
                        ? resolvedPlace.getAddress().trim()
                        : (resolvedPlace != null && StringUtils.hasText(resolvedPlace.getName())
                                ? resolvedPlace.getName().trim()
                                : (StringUtils.hasText(activity.location()) ? activity.location().trim() : null));
                Double resolvedLat = resolvedPlace != null && resolvedPlace.getLatitude() != null
                        ? Double.valueOf(resolvedPlace.getLatitude().doubleValue())
                        : activity.latitude();
                Double resolvedLng = resolvedPlace != null && resolvedPlace.getLongitude() != null
                        ? Double.valueOf(resolvedPlace.getLongitude().doubleValue())
                        : activity.longitude();

                activityResponses.add(new ItineraryResponseDto.ActivityResponse(
                        savedActivity.getId(),
                        savedActivity.getTitle(),
                        savedActivity.getDescription(),
                        resolvedLocation,
                        resolvedLat,
                        resolvedLng,
                        activity.startTime(),
                        activity.endTime(),
                        savedActivity.getEstimatedCost(),
                        true,
                        savedActivity.getNotes(),
                        savedActivity.getStatus(),
                        placeId,
                        isVerified
                ));

                Map<String, Object> snapshotActivity = new LinkedHashMap<>();
                snapshotActivity.put("id", savedActivity.getId());
                snapshotActivity.put("placeId", placeId);
                snapshotActivity.put("isVerified", isVerified);
                snapshotActivity.put("title", savedActivity.getTitle());
                snapshotActivity.put("description", savedActivity.getDescription());
                snapshotActivity.put("startTime", savedActivity.getStartTime().toString());
                snapshotActivity.put("endTime", savedActivity.getEndTime().toString());
                snapshotActivity.put("estimatedCost", savedActivity.getEstimatedCost());
                snapshotActivity.put("notes", savedActivity.getNotes());
                snapshotActivity.put("status", savedActivity.getStatus());
                snapshotActivities.add(snapshotActivity);
            }

            dayResponses.add(new ItineraryResponseDto.DayResponse(
                    savedDay.getId(),
                    savedDay.getDayNumber(),
                    savedDay.getDate(),
                    savedDay.getSummary(),
                    activityResponses
            ));

            Map<String, Object> snapshotDay = new LinkedHashMap<>();
            snapshotDay.put("id", savedDay.getId());
            snapshotDay.put("dayNumber", savedDay.getDayNumber());
            snapshotDay.put("date", savedDay.getDate().toString());
            snapshotDay.put("summary", savedDay.getSummary());
            snapshotDay.put("activities", snapshotActivities);
            snapshotDays.add(snapshotDay);
        }

        ItineraryVersion version = new ItineraryVersion();
        version.setItineraryId(itinerary.getId());
        version.setVersionNumber(versionNumber);
        version.setSnapshot(buildSnapshotJson(snapshotDays));
        version.setChangeSummary(CHANGE_SUMMARY_AI);
        version.setCreatedBy(userId);
        itineraryVersionRepository.save(version);

        boolean budgetExceeded = trip.getBudget() != null
                && totalEstimatedCost.compareTo(trip.getBudget()) > 0;

        return new ItineraryResponseDto(
                itinerary.getId(),
                trip.getId(),
                true,
                versionNumber,
                versionNumber,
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

    private Trip loadOwnedTrip(Long tripId, Long userId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến đi"));
        return assertOwned(trip, userId);
    }

    private Trip loadOwnedTripForUpdate(Long tripId, Long userId) {
        Trip trip = tripRepository.findByIdForUpdate(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến đi"));
        return assertOwned(trip, userId);
    }

    private Trip assertOwned(Trip trip, Long userId) {
        if (!trip.getUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền tạo lịch trình cho chuyến đi này");
        }
        return trip;
    }

    private String resolveDestinationName(Long destinationId) {
        if (destinationId == null) {
            return null;
        }
        return destinationRepository.findById(destinationId)
                .map(Destination::getName)
                .orElse(null);
    }

    private List<String> resolveInterests(Optional<UserPreference> userPreference) {
        List<String> parsed = userPreference
                .map(UserPreference::getInterests)
                .filter(StringUtils::hasText)
                .map(raw -> Arrays.stream(raw.split(","))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .toList())
                .orElse(List.of());
        return parsed.isEmpty() ? PromptTemplateLoader.DEFAULT_BALANCED_INTERESTS : parsed;
    }

    private Map<String, VerifiedPlaceCandidate> preVerifyPlaces(
            Long destinationId,
            String destinationName,
            AiItineraryPayload payload
    ) {
        Map<String, VerifiedPlaceCandidate> result = new LinkedHashMap<>();
        if (placePersistenceService == null || payload == null || payload.days() == null) {
            return result;
        }
        for (AiItineraryPayload.AiDay day : payload.days()) {
            for (AiItineraryPayload.AiActivity activity : day.activities()) {
                String placeName = extractPlaceName(activity);
                String key = normalizePlaceKey(placeName);
                if (!StringUtils.hasText(key) || result.containsKey(key)) {
                    continue;
                }
                Optional<Place> alreadyVerified =
                        placePersistenceService.findExistingVerifiedPlace(destinationId, placeName);
                if (alreadyVerified.isPresent()) {
                    continue;
                }
                VerifiedPlaceCandidate verified = placePersistenceService.verifyCandidate(
                        destinationName,
                        new AiPlaceCandidate(
                                placeName,
                                null,
                                activity.location(),
                                activity.latitude(),
                                activity.longitude(),
                                normalizeCost(activity.estimatedCost())
                        )
                );
                result.put(key, verified);
            }
        }
        return result;
    }

    private Place persistPlaceForActivity(
            Long destinationId,
            AiItineraryPayload.AiActivity activity,
            Map<String, VerifiedPlaceCandidate> preVerifiedByKey
    ) {
        if (placePersistenceService == null) {
            return null;
        }
        String placeName = extractPlaceName(activity);
        Optional<Place> alreadyVerified =
                placePersistenceService.findExistingVerifiedPlace(destinationId, placeName);
        if (alreadyVerified.isPresent()) {
            return alreadyVerified.get();
        }
        VerifiedPlaceCandidate candidate = preVerifiedByKey.get(normalizePlaceKey(placeName));
        if (candidate == null) {
            return null;
        }
        return placePersistenceService.persistVerifiedCandidate(destinationId, candidate);
    }

    private String extractPlaceName(AiItineraryPayload.AiActivity activity) {
        if (StringUtils.hasText(activity.location())) {
            return activity.location().trim();
        }
        return activity.title() == null ? "" : activity.title().trim();
    }

    private String normalizePlaceKey(String placeName) {
        if (!StringUtils.hasText(placeName)) {
            return "";
        }
        return placeName.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private <T> T executeInTransaction(Supplier<T> action) {
        if (transactionTemplate == null) {
            return action.get();
        }
        return transactionTemplate.execute(status -> action.get());
    }

    private boolean verifyPlace(AiItineraryPayload.AiActivity activity, String destinationName) {
        String placeName = StringUtils.hasText(activity.location())
                ? activity.location().trim()
                : activity.title();
        VerifiablePlace place = new VerifiablePlace(
                placeName,
                activity.latitude(),
                activity.longitude(),
                false
        );
        return placeVerificationService.verifyPlace(place, destinationName);
    }

    private BigDecimal normalizeCost(BigDecimal cost) {
        if (cost == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return cost.setScale(2, RoundingMode.HALF_UP);
    }

    // The activity table has no location column; keep the location at the
    // front of notes so the confirmed itinerary does not lose it.
    private String buildActivityNotes(AiItineraryPayload.AiActivity activity) {
        String location = activity.location() == null ? null : activity.location().trim();
        String notes = activity.notes() == null ? null : activity.notes().trim();
        if (!StringUtils.hasText(location)) {
            return StringUtils.hasText(notes) ? notes : null;
        }
        String locationPart = "Địa điểm: " + location;
        if (!StringUtils.hasText(notes)) {
            return locationPart;
        }
        return locationPart + " | " + notes;
    }

    private String buildSnapshotJson(List<Map<String, Object>> snapshotDays) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("days", snapshotDays);
        return objectMapper.writeValueAsString(snapshot);
    }
}
