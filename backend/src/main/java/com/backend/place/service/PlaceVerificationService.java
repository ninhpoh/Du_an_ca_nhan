package com.backend.place.service;

import com.backend.common.exception.GeocodingException;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.config.StadiaGeocodingProperties;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.place.model.VerifiablePlace;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class PlaceVerificationService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final StadiaGeocodingClient geocodingClient;
    private final StadiaGeocodingProperties properties;

    public PlaceVerificationService(
            StadiaGeocodingClient geocodingClient,
            StadiaGeocodingProperties properties
    ) {
        this.geocodingClient = geocodingClient;
        this.properties = properties;
    }

    public boolean verifyPlace(VerifiablePlace place, String destinationName) {
        if (place == null
                || !StringUtils.hasText(place.getName())
                || place.getLatitude() == null
                || place.getLongitude() == null
                || !Double.isFinite(place.getLatitude())
                || !Double.isFinite(place.getLongitude())) {
            if (place != null) {
                place.setVerified(false);
            }
            return false;
        }

        String query = buildVerificationQuery(place.getName(), destinationName);

        List<PlaceSearchResultDto> candidates;
        try {
            candidates = geocodingClient.search(query);
        } catch (GeocodingException ex) {
            log.warn("Place verification failed gracefully [{}]: {}",
                    ex.getErrorCode(), ex.getMessage());
            place.setVerified(false);
            return false;
        }

        if (candidates == null || candidates.isEmpty()) {
            place.setVerified(false);
            return false;
        }

        double thresholdKm = Math.max(0.0, properties.getVerificationThresholdKm());
        boolean matched = candidates.stream().anyMatch(candidate ->
                haversineKm(
                        place.getLatitude(),
                        place.getLongitude(),
                        candidate.lat(),
                        candidate.lng()
                ) <= thresholdKm
        );

        place.setVerified(matched);
        return matched;
    }

    private String buildVerificationQuery(String placeName, String destinationName) {
        String trimmedName = placeName.trim();
        if (!StringUtils.hasText(destinationName)) {
            return trimmedName;
        }
        return trimmedName + ", " + destinationName.trim();
    }

    static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }
}
