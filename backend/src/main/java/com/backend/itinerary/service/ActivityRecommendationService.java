package com.backend.itinerary.service;

import com.backend.ai.client.AiItineraryClient;
import com.backend.ai.client.PromptTemplateLoader;
import com.backend.ai.dto.AiActivitySuggestionContext;
import com.backend.ai.dto.AiActivitySuggestionContext.ExistingActivitySlot;
import com.backend.ai.dto.AiActivitySuggestionsPayload;
import com.backend.ai.dto.AiItineraryPayload;
import com.backend.ai.dto.AiTripContext;
import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.ApiErrorResponse;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.itinerary.dto.ActivitySuggestionDto;
import com.backend.itinerary.dto.SuggestActivitiesRequest;
import com.backend.itinerary.entity.Activity;
import com.backend.itinerary.entity.Itinerary;
import com.backend.itinerary.entity.ItineraryDay;
import com.backend.itinerary.repository.ActivityRepository;
import com.backend.itinerary.repository.ItineraryDayRepository;
import com.backend.itinerary.repository.ItineraryRepository;
import com.backend.place.model.VerifiablePlace;
import com.backend.place.service.PlaceVerificationService;
import com.backend.trip.entity.Trip;
import com.backend.trip.repository.TripRepository;
import com.backend.user.entity.UserPreference;
import com.backend.user.repository.UserPreferenceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Generates preference-aware activity suggestions for a specific itinerary day
 * without mutating the itinerary (BR-010), marking all AI costs as estimated (BR-011),
 * checking time conflicts (BR-006), verifying places (BR-014), and checking remaining budget (BR-015).
 */
@Service
public class ActivityRecommendationService {

    private static final int MAX_SUGGESTIONS = 5;
    private static final int MAX_TITLE_LENGTH = 200;
    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";

    private final TripRepository tripRepository;
    private final DestinationRepository destinationRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final ItineraryRepository itineraryRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final ActivityRepository activityRepository;
    private final AiItineraryClient aiItineraryClient;
    private final PlaceVerificationService placeVerificationService;

    public ActivityRecommendationService(
            TripRepository tripRepository,
            DestinationRepository destinationRepository,
            UserPreferenceRepository userPreferenceRepository,
            ItineraryRepository itineraryRepository,
            ItineraryDayRepository itineraryDayRepository,
            ActivityRepository activityRepository,
            AiItineraryClient aiItineraryClient,
            PlaceVerificationService placeVerificationService
    ) {
        this.tripRepository = tripRepository;
        this.destinationRepository = destinationRepository;
        this.userPreferenceRepository = userPreferenceRepository;
        this.itineraryRepository = itineraryRepository;
        this.itineraryDayRepository = itineraryDayRepository;
        this.activityRepository = activityRepository;
        this.aiItineraryClient = aiItineraryClient;
        this.placeVerificationService = placeVerificationService;
    }

    public List<ActivitySuggestionDto> suggestActivities(
            Long tripId,
            Long dayId,
            Long userId,
            SuggestActivitiesRequest request
    ) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến đi"));
        if (!trip.getUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền gợi ý hoạt động cho chuyến đi này");
        }

        Itinerary itinerary = itineraryRepository.findByTripId(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch trình của chuyến đi"));
        ItineraryDay day = itineraryDayRepository.findById(dayId)
                .filter(candidate -> itinerary.getId().equals(candidate.getItineraryId()))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ngày trong lịch trình"));

        List<Activity> existingActivities = activityRepository.findByItineraryDayIdOrderByStartTimeAsc(dayId);
        List<ExistingActivitySlot> existingSlots = existingActivities.stream()
                .map(act -> new ExistingActivitySlot(
                        act.getTitle(),
                        act.getStartTime() == null ? null : act.getStartTime().toLocalTime(),
                        act.getEndTime() == null ? null : act.getEndTime().toLocalTime()
                ))
                .toList();

        Optional<UserPreference> userPref = userPreferenceRepository.findByUser_Id(userId);
        String travelStyle = resolveTravelStyle(trip, userPref);
        List<String> interests = resolveInterests(userPref);
        String destinationName = resolveDestinationName(trip.getDestinationId());
        String sanitizedNotes = request == null
                ? ""
                : PromptTemplateLoader.sanitizeNotes(request.notes());
        String preferredPeriod = normalizePeriod(request == null ? null : request.period());

        AiTripContext tripContext = new AiTripContext(
                destinationName,
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getBudget(),
                trip.getCurrency(),
                trip.getNumberOfPeople(),
                travelStyle,
                interests,
                sanitizedNotes,
                true,
                DEFAULT_TIMEZONE
        );

        BigDecimal remainingBudget = computeRemainingBudget(trip, itinerary);

        AiActivitySuggestionContext suggestionContext = new AiActivitySuggestionContext(
                tripContext,
                day.getDayNumber(),
                day.getDate(),
                existingSlots,
                preferredPeriod,
                sanitizedNotes,
                remainingBudget
        );

        AiActivitySuggestionsPayload payload = aiItineraryClient.suggestActivities(suggestionContext);
        validateSuggestionsPayload(payload);

        List<ActivitySuggestionDto> suggestions = new ArrayList<>();

        for (AiItineraryPayload.AiActivity activity : payload.activities()) {
            if (suggestions.size() >= MAX_SUGGESTIONS) {
                break;
            }
            BigDecimal estimatedCost = activity.estimatedCost().setScale(2, RoundingMode.HALF_UP);
            boolean verified = verifyPlace(activity, destinationName);
            boolean timeConflict = hasTimeConflict(activity.startTime(), activity.endTime(), existingSlots);
            boolean exceedsBudget = remainingBudget != null
                    && estimatedCost.compareTo(BigDecimal.ZERO) > 0
                    && estimatedCost.compareTo(remainingBudget) > 0;

            suggestions.add(new ActivitySuggestionDto(
                    activity.title().trim(),
                    activity.description(),
                    activity.location(),
                    activity.latitude(),
                    activity.longitude(),
                    activity.startTime(),
                    activity.endTime(),
                    estimatedCost,
                    true,
                    verified,
                    timeConflict,
                    exceedsBudget,
                    activity.notes()
            ));
        }

        return List.copyOf(suggestions);
    }

    private void validateSuggestionsPayload(AiActivitySuggestionsPayload payload) {
        List<ApiErrorResponse.FieldIssue> issues = new ArrayList<>();
        if (payload == null || payload.activities() == null || payload.activities().isEmpty()) {
            issues.add(new ApiErrorResponse.FieldIssue("activities", "Danh sách gợi ý hoạt động không được để trống"));
            throw new AiSchemaValidationException("AI trả dữ liệu sai cấu trúc", issues);
        }

        for (int i = 0; i < payload.activities().size(); i++) {
            AiItineraryPayload.AiActivity activity = payload.activities().get(i);
            String prefix = "activities[" + i + "]";
            if (activity == null) {
                issues.add(new ApiErrorResponse.FieldIssue(prefix, "Hoạt động gợi ý không được để trống"));
                continue;
            }
            if (!StringUtils.hasText(activity.title())) {
                issues.add(new ApiErrorResponse.FieldIssue(prefix + ".title", "Thiếu tiêu đề hoạt động"));
            } else if (activity.title().trim().length() > MAX_TITLE_LENGTH) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        prefix + ".title",
                        "ERR-006: Tiêu đề hoạt động không được vượt quá " + MAX_TITLE_LENGTH + " ký tự"
                ));
            }
            if (activity.estimatedCost() == null || activity.estimatedCost().compareTo(BigDecimal.ZERO) < 0) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        prefix + ".estimatedCost",
                        "Chi phí ước tính phải lớn hơn hoặc bằng 0"
                ));
            }
            if (activity.startTime() == null || activity.endTime() == null) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        prefix + ".startTime",
                        "Thiếu thời gian bắt đầu hoặc kết thúc"
                ));
            } else if (!activity.endTime().isAfter(activity.startTime())) {
                issues.add(new ApiErrorResponse.FieldIssue(
                        prefix + ".endTime",
                        "BR-005: Thời gian kết thúc hoạt động phải sau thời gian bắt đầu"
                ));
            }
        }

        if (!issues.isEmpty()) {
            throw new AiSchemaValidationException("AI trả dữ liệu sai cấu trúc", issues);
        }
    }

    private boolean hasTimeConflict(
            LocalTime candidateStart,
            LocalTime candidateEnd,
            List<ExistingActivitySlot> existingSlots
    ) {
        if (candidateStart == null || candidateEnd == null || existingSlots == null) {
            return false;
        }
        for (ExistingActivitySlot slot : existingSlots) {
            if (slot.startTime() == null || slot.endTime() == null) {
                continue;
            }
            if (candidateStart.isBefore(slot.endTime()) && slot.startTime().isBefore(candidateEnd)) {
                return true;
            }
        }
        return false;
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

    private BigDecimal computeRemainingBudget(Trip trip, Itinerary itinerary) {
        if (trip.getBudget() == null) {
            return null;
        }
        BigDecimal currentTotal = itinerary.getTotalEstimatedCost() == null
                ? BigDecimal.ZERO
                : itinerary.getTotalEstimatedCost();
        return trip.getBudget().subtract(currentTotal);
    }

    private String resolveTravelStyle(Trip trip, Optional<UserPreference> userPref) {
        if (StringUtils.hasText(trip.getTravelStyle())) {
            return trip.getTravelStyle().trim();
        }
        return userPref
                .map(UserPreference::getTravelStyle)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .orElse(null);
    }

    private List<String> resolveInterests(Optional<UserPreference> userPref) {
        List<String> parsed = userPref
                .map(UserPreference::getInterests)
                .filter(StringUtils::hasText)
                .map(raw -> Arrays.stream(raw.split(","))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .toList())
                .orElse(List.of());
        return parsed.isEmpty() ? PromptTemplateLoader.DEFAULT_BALANCED_INTERESTS : parsed;
    }

    private String resolveDestinationName(Long destinationId) {
        if (destinationId == null) {
            return null;
        }
        return destinationRepository.findById(destinationId)
                .map(Destination::getName)
                .orElse(null);
    }

    private String normalizePeriod(String period) {
        if (!StringUtils.hasText(period)) {
            return null;
        }
        return period.trim().toUpperCase(Locale.ROOT);
    }
}
