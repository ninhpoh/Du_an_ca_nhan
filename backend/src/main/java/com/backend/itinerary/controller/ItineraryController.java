package com.backend.itinerary.controller;

import com.backend.itinerary.dto.ActivitySuggestionDto;
import com.backend.itinerary.dto.ActivityUpsertRequest;
import com.backend.itinerary.dto.ConfirmItineraryRequest;
import com.backend.itinerary.dto.GenerateItineraryRequest;
import com.backend.itinerary.dto.ItineraryPreviewDto;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.dto.ReorderActivitiesRequest;
import com.backend.itinerary.dto.SuggestActivitiesRequest;
import com.backend.itinerary.service.ActivityRecommendationService;
import com.backend.itinerary.service.ItineraryGenerationService;
import com.backend.itinerary.service.ItineraryQueryService;
import com.backend.itinerary.service.ManualActivityService;
import com.backend.security.JwtPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/trips/{tripId}/itinerary")
public class ItineraryController {

    private final ItineraryGenerationService itineraryGenerationService;
    private final ItineraryQueryService itineraryQueryService;
    private final ManualActivityService manualActivityService;
    private final ActivityRecommendationService activityRecommendationService;

    @Autowired
    public ItineraryController(
            ItineraryGenerationService itineraryGenerationService,
            ItineraryQueryService itineraryQueryService,
            ManualActivityService manualActivityService,
            ActivityRecommendationService activityRecommendationService
    ) {
        this.itineraryGenerationService = itineraryGenerationService;
        this.itineraryQueryService = itineraryQueryService;
        this.manualActivityService = manualActivityService;
        this.activityRecommendationService = activityRecommendationService;
    }

    @GetMapping
    public ItineraryResponseDto getItinerary(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId
    ) {
        return itineraryQueryService.getItinerary(tripId, principal.userId());
    }

    @PostMapping("/days/{dayId}/activities")
    @ResponseStatus(HttpStatus.CREATED)
    public ItineraryResponseDto addActivity(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId,
            @PathVariable("dayId") Long dayId,
            @Valid @RequestBody ActivityUpsertRequest request
    ) {
        return manualActivityService.addActivity(tripId, dayId, principal.userId(), request);
    }

    @PutMapping("/activities/{activityId}")
    public ItineraryResponseDto updateActivity(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId,
            @PathVariable("activityId") Long activityId,
            @Valid @RequestBody ActivityUpsertRequest request
    ) {
        return manualActivityService.updateActivity(tripId, activityId, principal.userId(), request);
    }

    @DeleteMapping("/activities/{activityId}")
    public ItineraryResponseDto deleteActivity(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId,
            @PathVariable("activityId") Long activityId
    ) {
        return manualActivityService.deleteActivity(tripId, activityId, principal.userId());
    }

    @PatchMapping("/days/{dayId}/activities/reorder")
    public ItineraryResponseDto reorderActivities(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId,
            @PathVariable("dayId") Long dayId,
            @Valid @RequestBody ReorderActivitiesRequest request
    ) {
        return manualActivityService.reorderActivities(tripId, dayId, principal.userId(), request);
    }

    @PostMapping("/generate")
    public ItineraryPreviewDto generateItinerary(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId,
            @RequestBody(required = false) @Valid GenerateItineraryRequest request
    ) {
        return itineraryGenerationService.generatePreview(tripId, principal.userId(), request);
    }

    @PostMapping("/confirm")
    public ItineraryResponseDto confirmGeneratedItinerary(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId,
            @Valid @RequestBody ConfirmItineraryRequest request
    ) {
        return itineraryGenerationService.confirmGeneratedItinerary(tripId, principal.userId(), request);
    }

    @PostMapping("/days/{dayId}/suggest-activities")
    public List<ActivitySuggestionDto> suggestActivities(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("tripId") Long tripId,
            @PathVariable("dayId") Long dayId,
            @RequestBody(required = false) @Valid SuggestActivitiesRequest request
    ) {
        return activityRecommendationService.suggestActivities(
                tripId,
                dayId,
                principal.userId(),
                request
        );
    }
}
