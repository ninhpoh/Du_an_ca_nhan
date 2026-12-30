package com.backend.destination.service;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.GeocodingException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.dto.DestinationDetailDto;
import com.backend.destination.dto.DestinationSearchResponse;
import com.backend.destination.dto.DestinationSummaryDto;
import com.backend.destination.dto.PlaceSummaryDto;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.place.entity.Place;
import com.backend.place.repository.PlaceRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class DestinationService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int MIN_EXTERNAL_QUERY_LENGTH = 2;
    private static final String SOURCE_CURATED = "CURATED";
    private static final String SOURCE_STADIA = "STADIA";
    private static final Set<String> VIETNAM_COUNTRY_ALIASES = Set.of("vn", "vietnam", "viet nam");

    private final DestinationRepository destinationRepository;
    private final PlaceRepository placeRepository;
    private final StadiaGeocodingClient stadiaGeocodingClient;

    public DestinationService(
            DestinationRepository destinationRepository,
            PlaceRepository placeRepository,
            StadiaGeocodingClient stadiaGeocodingClient
    ) {
        this.destinationRepository = destinationRepository;
        this.placeRepository = placeRepository;
        this.stadiaGeocodingClient = stadiaGeocodingClient;
    }

    @Transactional(readOnly = true)
    public DestinationDetailDto getDetail(Long id) {
        Destination destination = destinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy điểm đến"));
        List<PlaceSummaryDto> places = placeRepository
                .findByDestinationIdOrderByIsVerifiedDescNameAsc(id)
                .stream()
                .map(this::fromPlace)
                .toList();
        return new DestinationDetailDto(
                destination.getId(),
                destination.getName(),
                destination.getCountry(),
                destination.getRegion(),
                destination.getDescription(),
                destination.getImageUrl(),
                destination.getLatitude(),
                destination.getLongitude(),
                places
        );
    }

    @Transactional(readOnly = true)
    public List<PlaceSummaryDto> getPlacesByDestination(Long destinationId) {
        if (!destinationRepository.existsById(destinationId)) {
            throw new ResourceNotFoundException("Không tìm thấy điểm đến");
        }
        return placeRepository
                .findByDestinationIdOrderByIsVerifiedDescNameAsc(destinationId)
                .stream()
                .map(this::fromPlace)
                .toList();
    }

    private PlaceSummaryDto fromPlace(Place place) {
        return new PlaceSummaryDto(
                place.getId(),
                place.getName(),
                place.getCategory(),
                place.getDescription(),
                place.getAddress(),
                place.getLatitude(),
                place.getLongitude(),
                place.getOpeningHours(),
                place.getEstimatedCost(),
                Boolean.TRUE.equals(place.getIsVerified())
        );
    }

    @Transactional(readOnly = true)
    public DestinationSearchResponse search(String q, String country, int page, int size) {
        if (page < 0) {
            throw new BusinessValidationException("page", "Số trang phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessValidationException(
                    "size",
                    "Kích thước trang phải từ 1 đến " + MAX_PAGE_SIZE
            );
        }

        String normalizedQuery = normalizeText(q);
        String normalizedCountry = normalizeText(country);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name"));
        Page<Destination> dbPage = destinationRepository.searchByKeyword(
                normalizedQuery,
                normalizedCountry,
                pageable
        );

        List<DestinationSummaryDto> items = new ArrayList<>();
        for (Destination destination : dbPage.getContent()) {
            items.add(fromDestination(destination));
        }
        long totalElements = dbPage.getTotalElements();
        boolean externalDegraded = false;

        boolean canQueryExternal = normalizedQuery != null
                && normalizedQuery.length() >= MIN_EXTERNAL_QUERY_LENGTH
                && items.size() < size
                && (normalizedCountry == null || isVietnam(normalizedCountry));

        if (canQueryExternal) {
            try {
                List<PlaceSearchResultDto> externalResults =
                        stadiaGeocodingClient.search(normalizedQuery);
                if (externalResults != null) {
                    Set<String> seenNames = new HashSet<>();
                    for (DestinationSummaryDto existing : items) {
                        seenNames.add(normalizeName(existing.name()));
                    }
                    for (PlaceSearchResultDto result : externalResults) {
                        if (items.size() >= size) {
                            break;
                        }
                        if (result == null || result.name() == null || result.name().isBlank()) {
                            continue;
                        }
                        if (!seenNames.add(normalizeName(result.name()))) {
                            continue;
                        }
                        items.add(fromExternal(result));
                        totalElements++;
                    }
                }
            } catch (GeocodingException ex) {
                // ERR-007 graceful degradation: DB results stay usable when Stadia fails.
                log.warn(
                        "Stadia destination search degraded [{}]: {}",
                        ex.getErrorCode(),
                        ex.getMessage()
                );
                externalDegraded = true;
            }
        }

        return new DestinationSearchResponse(
                List.copyOf(items),
                page,
                size,
                totalElements,
                externalDegraded
        );
    }

    private DestinationSummaryDto fromDestination(Destination destination) {
        return new DestinationSummaryDto(
                destination.getId(),
                destination.getName(),
                destination.getCountry(),
                destination.getRegion(),
                destination.getDescription(),
                destination.getImageUrl(),
                destination.getLatitude(),
                destination.getLongitude(),
                SOURCE_CURATED
        );
    }

    private DestinationSummaryDto fromExternal(PlaceSearchResultDto result) {
        String description = result.address() == null || result.address().isBlank()
                ? null
                : result.address().trim();
        return new DestinationSummaryDto(
                null,
                result.name().trim(),
                null,
                null,
                description,
                null,
                BigDecimal.valueOf(result.lat()),
                BigDecimal.valueOf(result.lng()),
                SOURCE_STADIA
        );
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeName(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isVietnam(String country) {
        String normalized = country.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("việt nam") || VIETNAM_COUNTRY_ALIASES.contains(normalized);
    }
}
