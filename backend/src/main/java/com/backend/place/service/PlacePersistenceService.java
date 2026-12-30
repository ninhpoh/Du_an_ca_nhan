package com.backend.place.service;

import com.backend.common.exception.GeocodingException;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.place.entity.Place;
import com.backend.place.model.VerifiablePlace;
import com.backend.place.repository.PlaceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Verifies AI-proposed places against Stadia Geocoding (BR-014, ERR-007)
 * and persists deduplicated {@link Place} records when a destination is known.
 */
@Slf4j
@Service
public class PlacePersistenceService {

    private static final int MAX_NAME_LENGTH = 200;
    private static final int MAX_CATEGORY_LENGTH = 50;
    private static final int MAX_ADDRESS_LENGTH = 255;

    private final PlaceRepository placeRepository;
    private final PlaceVerificationService placeVerificationService;
    private final StadiaGeocodingClient stadiaGeocodingClient;

    @Autowired
    public PlacePersistenceService(
            PlaceRepository placeRepository,
            PlaceVerificationService placeVerificationService,
            StadiaGeocodingClient stadiaGeocodingClient
    ) {
        this.placeRepository = placeRepository;
        this.placeVerificationService = placeVerificationService;
        this.stadiaGeocodingClient = stadiaGeocodingClient;
    }

    public Place resolveOrCreatePlace(
            Long destinationId,
            String destinationName,
            AiPlaceCandidate candidate
    ) {
        if (candidate == null || !StringUtils.hasText(candidate.name())) {
            return blankTransientPlace();
        }

        String normalizedName = truncate(normalizeWhitespace(candidate.name()), MAX_NAME_LENGTH);
        Optional<Place> existingOpt = findExistingPlace(destinationId, normalizedName);
        if (existingOpt.isPresent() && Boolean.TRUE.equals(existingOpt.get().getIsVerified())) {
            return existingOpt.get();
        }

        VerifiedPlaceCandidate verified = verifyCandidate(destinationName, candidate);
        return persistVerifiedCandidate(destinationId, verified);
    }

    /**
     * Checks whether a verified place row already exists for {@code destinationId},
     * allowing callers to skip external Stadia HTTP verification before opening a DB write transaction.
     */
    public Optional<Place> findExistingVerifiedPlace(Long destinationId, String rawName) {
        if (destinationId == null || placeRepository == null || !StringUtils.hasText(rawName)) {
            return Optional.empty();
        }
        String normalizedName = truncate(normalizeWhitespace(rawName), MAX_NAME_LENGTH);
        return placeRepository.findFirstByDestinationIdAndNameIgnoreCase(destinationId, normalizedName)
                .filter(existing -> Boolean.TRUE.equals(existing.getIsVerified()));
    }

    /**
     * Executes Stadia geocoding verification and coordinate/address normalization without
     * holding a database transaction or row lock.
     */
    public VerifiedPlaceCandidate verifyCandidate(String destinationName, AiPlaceCandidate candidate) {
        if (candidate == null || !StringUtils.hasText(candidate.name())) {
            return new VerifiedPlaceCandidate(null, null, null, null, null, null, false, false);
        }

        String normalizedName = truncate(normalizeWhitespace(candidate.name()), MAX_NAME_LENGTH);
        Double validLat = sanitizeLatitude(candidate.latitude());
        Double validLng = sanitizeLongitude(candidate.longitude());

        VerifiablePlace verifiable = new VerifiablePlace(normalizedName, validLat, validLng, false);
        boolean verified = verifySafely(verifiable, destinationName);

        PlaceSearchResultDto matched = verified
                ? findBestMatchSafely(normalizedName, destinationName, validLat, validLng)
                : null;

        Double resolvedLat = matched != null && isValidLatitude(matched.lat())
                ? Double.valueOf(matched.lat())
                : validLat;
        Double resolvedLng = matched != null && isValidLongitude(matched.lng())
                ? Double.valueOf(matched.lng())
                : validLng;

        String resolvedAddress = matched != null && StringUtils.hasText(matched.address())
                ? truncate(matched.address().trim(), MAX_ADDRESS_LENGTH)
                : (StringUtils.hasText(candidate.address())
                        ? truncate(candidate.address().trim(), MAX_ADDRESS_LENGTH)
                        : null);

        return new VerifiedPlaceCandidate(
                normalizedName,
                truncate(trimToNull(candidate.category()), MAX_CATEGORY_LENGTH),
                resolvedAddress,
                resolvedLat,
                resolvedLng,
                normalizeCost(candidate.estimatedCost()),
                verified,
                matched != null
        );
    }

    /**
     * Persists or deduplicates a previously verified candidate within the caller's transaction.
     */
    public Place persistVerifiedCandidate(Long destinationId, VerifiedPlaceCandidate candidate) {
        if (candidate == null || !StringUtils.hasText(candidate.normalizedName())) {
            return blankTransientPlace();
        }

        if (destinationId == null || placeRepository == null) {
            return buildPlace(destinationId, candidate);
        }

        Optional<Place> existingOpt = findExistingPlace(destinationId, candidate.normalizedName());
        if (existingOpt.isPresent()) {
            Place existing = existingOpt.get();
            if (Boolean.TRUE.equals(existing.getIsVerified())) {
                return existing;
            }
            if (candidate.verified()) {
                existing.setIsVerified(true);
                applyVerifiedMetadata(existing, candidate);
                return placeRepository.save(existing);
            }
            return existing;
        }

        Place place = buildPlace(destinationId, candidate);
        return placeRepository.save(place);
    }

    private Optional<Place> findExistingPlace(Long destinationId, String normalizedName) {
        if (destinationId == null || placeRepository == null) {
            return Optional.empty();
        }
        return placeRepository.findFirstByDestinationIdAndNameIgnoreCase(destinationId, normalizedName);
    }

    private boolean verifySafely(VerifiablePlace verifiable, String destinationName) {
        if (placeVerificationService == null) {
            return false;
        }
        try {
            return placeVerificationService.verifyPlace(verifiable, destinationName);
        } catch (GeocodingException ex) {
            log.warn("Place verification degraded to unverified [{}]: {}",
                    ex.getErrorCode(), ex.getMessage());
            return false;
        }
    }

    private PlaceSearchResultDto findBestMatchSafely(
            String placeName,
            String destinationName,
            Double lat,
            Double lng
    ) {
        if (stadiaGeocodingClient == null || lat == null || lng == null) {
            return null;
        }
        String query = StringUtils.hasText(destinationName)
                ? placeName + ", " + destinationName.trim()
                : placeName;
        try {
            List<PlaceSearchResultDto> results = stadiaGeocodingClient.search(query);
            if (results == null || results.isEmpty()) {
                return null;
            }
            return results.stream()
                    .min(Comparator.comparingDouble(
                            r -> PlaceVerificationService.haversineKm(lat, lng, r.lat(), r.lng())))
                    .orElse(null);
        } catch (GeocodingException ex) {
            log.warn("Stadia coordinate normalization skipped [{}]: {}",
                    ex.getErrorCode(), ex.getMessage());
            return null;
        }
    }

    private Place blankTransientPlace() {
        Place blank = new Place();
        blank.setIsVerified(false);
        return blank;
    }

    private Place buildPlace(Long destinationId, VerifiedPlaceCandidate candidate) {
        Place place = new Place();
        place.setDestinationId(destinationId);
        place.setName(candidate.normalizedName());
        place.setCategory(candidate.category());
        place.setAddress(candidate.resolvedAddress());
        place.setLatitude(toLatitudeDecimal(candidate.resolvedLat()));
        place.setLongitude(toLongitudeDecimal(candidate.resolvedLng()));
        place.setEstimatedCost(candidate.estimatedCost());
        place.setIsVerified(candidate.verified());
        return place;
    }

    private void applyVerifiedMetadata(Place existing, VerifiedPlaceCandidate candidate) {
        if (candidate.hasStadiaMatch()) {
            if (StringUtils.hasText(candidate.resolvedAddress())) {
                existing.setAddress(candidate.resolvedAddress());
            }
            if (candidate.resolvedLat() != null) {
                existing.setLatitude(toLatitudeDecimal(candidate.resolvedLat()));
            }
            if (candidate.resolvedLng() != null) {
                existing.setLongitude(toLongitudeDecimal(candidate.resolvedLng()));
            }
        } else {
            if (!StringUtils.hasText(existing.getAddress()) && StringUtils.hasText(candidate.resolvedAddress())) {
                existing.setAddress(candidate.resolvedAddress());
            }
            if (existing.getLatitude() == null) {
                existing.setLatitude(toLatitudeDecimal(candidate.resolvedLat()));
            }
            if (existing.getLongitude() == null) {
                existing.setLongitude(toLongitudeDecimal(candidate.resolvedLng()));
            }
        }
        if (existing.getEstimatedCost() == null && candidate.estimatedCost() != null) {
            existing.setEstimatedCost(candidate.estimatedCost());
        }
    }

    private static String normalizeWhitespace(String value) {
        return value.trim().replaceAll("\\s+", " ");
    }

    private static String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private static boolean isValidLatitude(Double lat) {
        return lat != null && Double.isFinite(lat) && lat >= -90.0 && lat <= 90.0;
    }

    private static boolean isValidLongitude(Double lng) {
        return lng != null && Double.isFinite(lng) && lng >= -180.0 && lng <= 180.0;
    }

    private static Double sanitizeLatitude(Double lat) {
        return isValidLatitude(lat) ? lat : null;
    }

    private static Double sanitizeLongitude(Double lng) {
        return isValidLongitude(lng) ? lng : null;
    }

    private static BigDecimal toLatitudeDecimal(Double lat) {
        return isValidLatitude(lat)
                ? BigDecimal.valueOf(lat).setScale(7, RoundingMode.HALF_UP)
                : null;
    }

    private static BigDecimal toLongitudeDecimal(Double lng) {
        return isValidLongitude(lng)
                ? BigDecimal.valueOf(lng).setScale(7, RoundingMode.HALF_UP)
                : null;
    }

    private static BigDecimal normalizeCost(BigDecimal cost) {
        if (cost == null || cost.compareTo(BigDecimal.ZERO) < 0) {
            return null;
        }
        return cost.setScale(2, RoundingMode.HALF_UP);
    }

    public record AiPlaceCandidate(
            String name,
            String category,
            String address,
            Double latitude,
            Double longitude,
            BigDecimal estimatedCost
    ) {
    }

    public record VerifiedPlaceCandidate(
            String normalizedName,
            String category,
            String resolvedAddress,
            Double resolvedLat,
            Double resolvedLng,
            BigDecimal estimatedCost,
            boolean verified,
            boolean hasStadiaMatch
    ) {
    }
}
