package com.backend.itinerary.controller;

import com.backend.itinerary.dto.ConfirmItineraryRequest;
import com.backend.itinerary.dto.GenerateItineraryRequest;
import com.backend.itinerary.dto.ItineraryPreviewDto;
import com.backend.itinerary.dto.ItineraryResponseDto;
import com.backend.itinerary.service.ItineraryGenerationService;
import com.backend.security.JwtPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/trips/{tripId}/itinerary")
public class ItineraryController {

    private final ItineraryGenerationService itineraryGenerationService;

    public ItineraryController(ItineraryGenerationService itineraryGenerationService) {
        this.itineraryGenerationService = itineraryGenerationService;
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
}
