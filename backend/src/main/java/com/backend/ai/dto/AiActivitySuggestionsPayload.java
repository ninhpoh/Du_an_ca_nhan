package com.backend.ai.dto;

import java.util.List;

/**
 * Strict JSON schema expected from the LLM when suggesting activities for a day.
 */
public record AiActivitySuggestionsPayload(List<AiItineraryPayload.AiActivity> activities) {
}
