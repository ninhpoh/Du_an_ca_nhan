package com.backend.ai.client;

import com.backend.ai.config.GeminiProperties;
import com.backend.ai.dto.AiActivitySuggestionContext;
import com.backend.ai.dto.AiActivitySuggestionsPayload;
import com.backend.ai.dto.AiItineraryPayload;
import com.backend.ai.dto.AiTripContext;
import com.backend.common.exception.AiSchemaValidationException;
import com.backend.common.exception.AiServiceException;
import com.backend.common.exception.ApiErrorResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
public class GeminiItineraryClient implements AiItineraryClient {

    private static final String API_KEY_HEADER = "x-goog-api-key";
    private static final String GENERATE_PATH = "/models/{model}:generateContent";
    private static final String ERROR_CODE = "ERR-005";

    private final RestClient geminiRestClient;
    private final GeminiProperties properties;
    private final PromptTemplateLoader promptTemplateLoader;
    private final ObjectMapper strictMapper;

    @Autowired
    public GeminiItineraryClient(
            @Qualifier("geminiRestClient") RestClient geminiRestClient,
            GeminiProperties properties,
            PromptTemplateLoader promptTemplateLoader
    ) {
        this(geminiRestClient, properties, promptTemplateLoader, buildStrictMapper());
    }

    GeminiItineraryClient(
            RestClient geminiRestClient,
            GeminiProperties properties,
            PromptTemplateLoader promptTemplateLoader,
            ObjectMapper strictMapper
    ) {
        this.geminiRestClient = geminiRestClient;
        this.properties = properties;
        this.promptTemplateLoader = promptTemplateLoader;
        this.strictMapper = strictMapper;
    }

    @Override
    public AiItineraryPayload generateItinerary(AiTripContext context) {
        return invokePrompt(
                promptTemplateLoader.systemPrompt(),
                promptTemplateLoader.userPrompt(context),
                AiItineraryPayload.class
        );
    }

    @Override
    public AiActivitySuggestionsPayload suggestActivities(AiActivitySuggestionContext context) {
        return invokePrompt(
                promptTemplateLoader.suggestActivitiesSystemPrompt(),
                promptTemplateLoader.suggestActivitiesUserPrompt(context),
                AiActivitySuggestionsPayload.class
        );
    }

    private <T> T invokePrompt(String systemPrompt, String userPrompt, Class<T> payloadType) {
        String apiKey = properties.getApiKey();
        if (!StringUtils.hasText(apiKey)) {
            log.warn("Gemini API key is not configured");
            throw new AiServiceException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    ERROR_CODE,
                    "Dịch vụ AI chưa được cấu hình sẵn sàng"
            );
        }

        GeminiResponse response = executeWithRetry(systemPrompt, userPrompt, apiKey.trim());
        String jsonText = extractText(response);
        return parsePayload(jsonText, payloadType);
    }

    private GeminiResponse executeWithRetry(String systemPrompt, String userPrompt, String apiKey) {
        int maxAttempts = Math.max(1, 1 + properties.getMaxRetries());
        Map<String, Object> requestBody = buildRequestBody(systemPrompt, userPrompt);
        RuntimeException lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return geminiRestClient.post()
                        .uri(GENERATE_PATH, properties.getModel())
                        .header(API_KEY_HEADER, apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(requestBody)
                        .retrieve()
                        .body(GeminiResponse.class);
            } catch (RestClientResponseException ex) {
                HttpStatusCode status = ex.getStatusCode();
                if (isRetryableStatus(status) && attempt < maxAttempts) {
                    log.warn("Gemini returned status {} on attempt {}/{}, retrying",
                            status.value(), attempt, maxAttempts);
                    sleepBackoff(attempt);
                    lastError = ex;
                    continue;
                }
                throw mapResponseException(status, ex);
            } catch (ResourceAccessException ex) {
                if (attempt < maxAttempts) {
                    log.warn("Gemini timeout/IO error on attempt {}/{}, retrying",
                            attempt, maxAttempts);
                    sleepBackoff(attempt);
                    lastError = ex;
                    continue;
                }
                log.error("Gemini failed after {} attempts due to timeout/network error", maxAttempts);
                throw new AiServiceException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        ERROR_CODE,
                        "Dịch vụ AI không phản hồi, vui lòng thử lại sau",
                        ex
                );
            }
        }

        throw new AiServiceException(
                HttpStatus.SERVICE_UNAVAILABLE,
                ERROR_CODE,
                "Dịch vụ AI tạm thời không khả dụng",
                lastError
        );
    }

    private Map<String, Object> buildRequestBody(String systemPrompt, String userPrompt) {
        return Map.of(
                "system_instruction", Map.of(
                        "parts", List.of(Map.of("text", systemPrompt))
                ),
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", userPrompt))
                )),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "temperature", 0.4
                )
        );
    }

    private boolean isRetryableStatus(HttpStatusCode status) {
        int code = status.value();
        return code == 429 || status.is5xxServerError();
    }

    private AiServiceException mapResponseException(
            HttpStatusCode status,
            RestClientResponseException ex
    ) {
        int code = status.value();
        if (code == 429) {
            log.warn("Gemini rate limited (429)");
            return new AiServiceException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    ERROR_CODE,
                    "Dịch vụ AI đang quá tải, vui lòng thử lại sau",
                    ex
            );
        }
        if (status.is5xxServerError()) {
            log.error("Gemini server error: {}", code);
            return new AiServiceException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    ERROR_CODE,
                    "Dịch vụ AI tạm thời không khả dụng, vui lòng thử lại sau",
                    ex
            );
        }
        log.error("Gemini rejected request with status {}", code);
        return new AiServiceException(
                HttpStatus.BAD_GATEWAY,
                ERROR_CODE,
                "Không thể kết nối tới dịch vụ AI, vui lòng thử lại sau",
                ex
        );
    }

    private void sleepBackoff(int attempt) {
        long delayMs = properties.getRetryBackoffMs() * attempt;
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private String extractText(GeminiResponse response) {
        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new AiServiceException(
                    HttpStatus.BAD_GATEWAY,
                    ERROR_CODE,
                    "Dịch vụ AI không trả về nội dung hợp lệ"
            );
        }
        GeminiResponse.Candidate candidate = response.candidates().getFirst();
        if (candidate == null
                || candidate.content() == null
                || candidate.content().parts() == null
                || candidate.content().parts().isEmpty()) {
            throw new AiServiceException(
                    HttpStatus.BAD_GATEWAY,
                    ERROR_CODE,
                    "Dịch vụ AI không trả về nội dung hợp lệ"
            );
        }
        StringBuilder text = new StringBuilder();
        for (GeminiResponse.Part part : candidate.content().parts()) {
            if (part != null && part.text() != null) {
                text.append(part.text());
            }
        }
        String jsonText = stripCodeFences(text.toString().trim());
        if (!StringUtils.hasText(jsonText)) {
            throw new AiServiceException(
                    HttpStatus.BAD_GATEWAY,
                    ERROR_CODE,
                    "Dịch vụ AI không trả về nội dung hợp lệ"
            );
        }
        return jsonText;
    }

    private String stripCodeFences(String text) {
        if (!text.startsWith("```")) {
            return text;
        }
        int newlineIdx = text.indexOf('\n');
        String withoutOpening;
        if (newlineIdx >= 0) {
            withoutOpening = text.substring(newlineIdx + 1);
        } else {
            // Single-line fence such as ```{"days":[]}``` or ```json{"days":[]}```.
            String afterTicks = text.substring(3).trim();
            if (afterTicks.regionMatches(true, 0, "json", 0, 4)) {
                afterTicks = afterTicks.substring(4);
            }
            withoutOpening = afterTicks;
        }
        String trimmed = withoutOpening.trim();
        if (trimmed.endsWith("```")) {
            return trimmed.substring(0, trimmed.length() - 3).trim();
        }
        return trimmed;
    }

    private <T> T parsePayload(String jsonText, Class<T> payloadType) {
        try {
            T payload = strictMapper.readValue(jsonText, payloadType);
            if (payload == null) {
                throw new AiSchemaValidationException(
                        "AI trả dữ liệu sai cấu trúc",
                        List.of(new ApiErrorResponse.FieldIssue("response", "ERR-006: Thiếu dữ liệu AI"))
                );
            }
            return payload;
        } catch (JacksonException ex) {
            log.warn("AI response failed strict schema parsing: {}", ex.getMessage());
            throw new AiSchemaValidationException(
                    "AI trả dữ liệu sai cấu trúc",
                    List.of(new ApiErrorResponse.FieldIssue(
                            "response",
                            "ERR-006: JSON không hợp lệ hoặc sai schema"
                    )),
                    ex
            );
        }
    }

    private static ObjectMapper buildStrictMapper() {
        return JsonMapper.builder()
                .findAndAddModules()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                .build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeminiResponse(List<Candidate> candidates) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        private record Candidate(Content content) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        private record Content(List<Part> parts) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        private record Part(String text) {
        }
    }
}
