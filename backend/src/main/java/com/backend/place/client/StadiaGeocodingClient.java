package com.backend.place.client;

import com.backend.common.exception.GeocodingException;
import com.backend.place.config.StadiaGeocodingProperties;
import com.backend.place.dto.PlaceSearchResultDto;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
public class StadiaGeocodingClient {

    private static final String SEARCH_PATH = "/geocoding/v1/search";
    private static final String COUNTRY_FILTER_VN = "VN";
    private static final String STADIA_AUTH_PREFIX = "Stadia-Auth ";

    private final RestClient stadiaRestClient;
    private final StadiaGeocodingProperties properties;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public StadiaGeocodingClient(
            @Qualifier("stadiaRestClient") RestClient stadiaRestClient,
            StadiaGeocodingProperties properties
    ) {
        this.stadiaRestClient = stadiaRestClient;
        this.properties = properties;
    }

    public List<PlaceSearchResultDto> search(String query) {
        if (!StringUtils.hasText(query)) {
            return List.of();
        }

        String normalizedQuery = query.trim();
        String cacheKey = normalizedQuery.toLowerCase(Locale.ROOT);
        List<PlaceSearchResultDto> cached = getFromCache(cacheKey);
        if (cached != null) {
            return cached;
        }

        String apiKey = properties.getApiKey();
        if (!StringUtils.hasText(apiKey)) {
            log.warn("Stadia Geocoding API key is not configured");
            throw new GeocodingException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Dịch vụ bản đồ chưa được cấu hình sẵn sàng"
            );
        }

        StadiaGeocodingResponse response = executeWithRetry(normalizedQuery, apiKey.trim());
        List<PlaceSearchResultDto> results = mapToDtos(response);
        putInCache(cacheKey, results);
        return results;
    }

    private StadiaGeocodingResponse executeWithRetry(String query, String apiKey) {
        int maxAttempts = Math.max(1, 1 + properties.getMaxRetries());
        RuntimeException lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return stadiaRestClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path(SEARCH_PATH)
                                .queryParam("text", query)
                                .queryParam("boundary.country", COUNTRY_FILTER_VN)
                                .build())
                        .header(HttpHeaders.AUTHORIZATION, STADIA_AUTH_PREFIX + apiKey)
                        .retrieve()
                        .body(StadiaGeocodingResponse.class);
            } catch (RestClientResponseException ex) {
                HttpStatusCode status = ex.getStatusCode();
                if (isRetryableStatus(status) && attempt < maxAttempts) {
                    log.warn("Stadia Geocoding returned status {} on attempt {}/{}, retrying",
                            status.value(), attempt, maxAttempts);
                    sleepBackoff(attempt);
                    lastError = ex;
                    continue;
                }
                throw mapResponseException(status, ex);
            } catch (ResourceAccessException ex) {
                if (attempt < maxAttempts) {
                    log.warn("Stadia Geocoding timeout/IO error on attempt {}/{}, retrying",
                            attempt, maxAttempts);
                    sleepBackoff(attempt);
                    lastError = ex;
                    continue;
                }
                log.error("Stadia Geocoding failed after {} attempts due to timeout/network error",
                        maxAttempts);
                throw new GeocodingException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Không thể kết nối tới dịch vụ bản đồ, vui lòng thử lại sau",
                        ex
                );
            }
        }

        throw new GeocodingException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Dịch vụ bản đồ tạm thời không khả dụng",
                lastError
        );
    }

    private boolean isRetryableStatus(HttpStatusCode status) {
        int code = status.value();
        return code == HttpStatus.TOO_MANY_REQUESTS.value() || status.is5xxServerError();
    }

    private GeocodingException mapResponseException(
            HttpStatusCode status,
            RestClientResponseException ex
    ) {
        int code = status.value();
        if (code == HttpStatus.TOO_MANY_REQUESTS.value()) {
            log.warn("Stadia Geocoding rate limited (429)");
            return new GeocodingException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Dịch vụ bản đồ đang quá tải, vui lòng thử lại sau",
                    ex
            );
        }
        if (status.is5xxServerError()) {
            log.error("Stadia Geocoding server error: {}", code);
            return new GeocodingException(
                    HttpStatus.BAD_GATEWAY,
                    "Dịch vụ bản đồ gặp sự cố tạm thời",
                    ex
            );
        }
        log.error("Stadia Geocoding rejected request with status {}", code);
        return new GeocodingException(
                HttpStatus.BAD_GATEWAY,
                "Không thể truy vấn dữ liệu địa điểm từ dịch vụ bản đồ",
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

    private List<PlaceSearchResultDto> mapToDtos(StadiaGeocodingResponse response) {
        if (response == null || response.features() == null || response.features().isEmpty()) {
            return List.of();
        }

        List<PlaceSearchResultDto> results = new ArrayList<>();
        for (StadiaGeocodingResponse.Feature feature : response.features()) {
            if (feature == null || feature.geometry() == null || feature.geometry().coordinates() == null) {
                continue;
            }
            List<Double> coords = feature.geometry().coordinates();
            if (coords.size() < 2 || coords.get(0) == null || coords.get(1) == null) {
                continue;
            }

            double lng = coords.get(0);
            double lat = coords.get(1);
            if (!Double.isFinite(lat) || !Double.isFinite(lng)) {
                continue;
            }

            StadiaGeocodingResponse.Properties props = feature.properties();
            String name = props != null && StringUtils.hasText(props.name())
                    ? props.name().trim()
                    : "";
            String address = extractAddress(props);
            if (!StringUtils.hasText(name)) {
                name = address;
            }
            if (!StringUtils.hasText(name)) {
                continue;
            }

            results.add(new PlaceSearchResultDto(name, address, lat, lng));
        }
        return List.copyOf(results);
    }

    private String extractAddress(StadiaGeocodingResponse.Properties props) {
        if (props == null) {
            return "";
        }
        if (StringUtils.hasText(props.label())) {
            return props.label().trim();
        }
        List<String> parts = new ArrayList<>();
        addIfText(parts, props.street());
        addIfText(parts, props.locality());
        addIfText(parts, props.region());
        addIfText(parts, props.country());
        return String.join(", ", parts);
    }

    private void addIfText(List<String> parts, String value) {
        if (StringUtils.hasText(value)) {
            parts.add(value.trim());
        }
    }

    private List<PlaceSearchResultDto> getFromCache(String cacheKey) {
        if (properties.getCacheTtlSeconds() <= 0) {
            return null;
        }
        CacheEntry entry = cache.get(cacheKey);
        if (entry == null) {
            return null;
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            cache.remove(cacheKey, entry);
            return null;
        }
        return entry.results();
    }

    private void putInCache(String cacheKey, List<PlaceSearchResultDto> results) {
        if (properties.getCacheTtlSeconds() <= 0 || properties.getCacheMaxSize() <= 0) {
            return;
        }
        if (cache.size() >= properties.getCacheMaxSize()) {
            cache.clear();
        }
        Instant expiresAt = Instant.now().plusSeconds(properties.getCacheTtlSeconds());
        cache.put(cacheKey, new CacheEntry(Objects.requireNonNullElse(results, List.of()), expiresAt));
    }

    private record CacheEntry(List<PlaceSearchResultDto> results, Instant expiresAt) {
    }
}
