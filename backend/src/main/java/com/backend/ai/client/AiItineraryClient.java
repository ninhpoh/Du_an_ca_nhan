package com.backend.ai.client;

import com.backend.ai.dto.AiActivitySuggestionContext;
import com.backend.ai.dto.AiActivitySuggestionsPayload;
import com.backend.ai.dto.AiItineraryPayload;
import com.backend.ai.dto.AiTripContext;

public interface AiItineraryClient {

    AiItineraryPayload generateItinerary(AiTripContext context);

    AiActivitySuggestionsPayload suggestActivities(AiActivitySuggestionContext context);
}
