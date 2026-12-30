package com.backend.trip.service;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.trip.dto.CreateTripRequest;
import com.backend.trip.dto.DestinationSummaryDto;
import com.backend.trip.dto.TripDetailResponse;
import com.backend.trip.dto.TripPageResponse;
import com.backend.trip.dto.TripResponse;
import com.backend.trip.dto.TripUpdateResponse;
import com.backend.trip.dto.UpdateTripRequest;
import com.backend.trip.entity.Trip;
import com.backend.trip.entity.TripMember;
import com.backend.trip.repository.TripMemberRepository;
import com.backend.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TripService {

    private static final String DEFAULT_CURRENCY = "VND";
    private static final String DEFAULT_STATUS = "DRAFT";
    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";
    private static final String OWNER_ROLE = "OWNER";
    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> ALLOWED_STATUSES =
            Set.of("DRAFT", "PLANNED", "COMPLETED", "CANCELLED");

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final DestinationRepository destinationRepository;

    public TripService(
            TripRepository tripRepository,
            TripMemberRepository tripMemberRepository,
            DestinationRepository destinationRepository
    ) {
        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.destinationRepository = destinationRepository;
    }

    @Transactional
    public TripResponse createTrip(Long userId, CreateTripRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessValidationException(
                    "endDate",
                    "BR-001: Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu"
            );
        }
        if (request.budget().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("budget", "BR-002: Ngân sách phải lớn hơn 0");
        }
        if (request.numberOfPeople() < 1) {
            throw new BusinessValidationException(
                    "numberOfPeople",
                    "BR-003: Số người phải lớn hơn hoặc bằng 1"
            );
        }

        String resolvedTimezone = resolveTimezone(request.timezone());
        String destinationName = resolveDestinationName(request.destinationId());

        Trip trip = new Trip();
        trip.setUserId(userId);
        trip.setDestinationId(request.destinationId());
        trip.setName(request.name().trim());
        trip.setOrigin(normalizeOptional(request.origin()));
        trip.setStartDate(request.startDate());
        trip.setEndDate(request.endDate());
        trip.setBudget(request.budget());
        trip.setCurrency(resolveCurrency(request.currency()));
        trip.setNumberOfPeople(request.numberOfPeople());
        trip.setTravelStyle(normalizeOptional(request.travelStyle()));
        trip.setStatus(DEFAULT_STATUS);
        Trip savedTrip = tripRepository.save(trip);

        TripMember ownerMember = new TripMember();
        ownerMember.setTripId(savedTrip.getId());
        ownerMember.setUserId(userId);
        ownerMember.setRole(OWNER_ROLE);
        tripMemberRepository.save(ownerMember);

        return toTripResponse(savedTrip, destinationName, resolvedTimezone);
    }

    @Transactional(readOnly = true)
    public TripPageResponse listTrips(Long userId, String status, int page, int size) {
        if (page < 0) {
            throw new BusinessValidationException("page", "Số trang phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessValidationException(
                    "size",
                    "Kích thước trang phải từ 1 đến " + MAX_PAGE_SIZE
            );
        }

        String normalizedStatus = normalizeStatus(status);
        PageRequest pageable = PageRequest.of(page, size);
        Page<Trip> tripPage = normalizedStatus == null
                ? tripRepository.findByUserIdOrderByUpdatedAtDesc(userId, pageable)
                : tripRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, normalizedStatus, pageable);

        Map<Long, String> destinationNames = loadDestinationNames(tripPage.getContent());
        List<TripResponse> items = tripPage.getContent().stream()
                .map(trip -> toTripResponse(
                        trip,
                        trip.getDestinationId() == null ? null : destinationNames.get(trip.getDestinationId()),
                        DEFAULT_TIMEZONE
                ))
                .toList();

        return new TripPageResponse(
                items,
                tripPage.getNumber(),
                tripPage.getSize(),
                tripPage.getTotalElements(),
                tripPage.getTotalPages()
        );
    }

    @Transactional
    public TripUpdateResponse updateTrip(Long userId, Long tripId, UpdateTripRequest request) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến đi"));
        if (!trip.getUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền chỉnh sửa chuyến đi này");
        }

        LocalDate oldStart = trip.getStartDate();
        LocalDate oldEnd = trip.getEndDate();
        LocalDate effectiveStart = request.startDate() != null ? request.startDate() : oldStart;
        LocalDate effectiveEnd = request.endDate() != null ? request.endDate() : oldEnd;
        if (effectiveEnd.isBefore(effectiveStart)) {
            throw new BusinessValidationException(
                    "endDate",
                    "BR-001: Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu"
            );
        }
        if (request.budget() != null && request.budget().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("budget", "BR-002: Ngân sách phải lớn hơn 0");
        }
        if (request.numberOfPeople() != null && request.numberOfPeople() < 1) {
            throw new BusinessValidationException(
                    "numberOfPeople",
                    "BR-003: Số người phải lớn hơn hoặc bằng 1"
            );
        }
        String resolvedTimezone = request.timezone() != null
                ? resolveTimezone(request.timezone())
                : DEFAULT_TIMEZONE;

        String destinationName;
        if (request.destinationId() != null && !request.destinationId().equals(trip.getDestinationId())) {
            destinationName = resolveDestinationName(request.destinationId());
            trip.setDestinationId(request.destinationId());
        } else if (trip.getDestinationId() != null) {
            destinationName = destinationRepository.findById(trip.getDestinationId())
                    .map(Destination::getName)
                    .orElse(null);
        } else {
            destinationName = null;
        }

        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new BusinessValidationException("name", "Tên chuyến đi không được để trống");
            }
            trip.setName(request.name().trim());
        }
        if (request.origin() != null) {
            trip.setOrigin(normalizeOptional(request.origin()));
        }
        if (request.currency() != null) {
            trip.setCurrency(resolveCurrency(request.currency()));
        }
        if (request.budget() != null) {
            trip.setBudget(request.budget());
        }
        if (request.numberOfPeople() != null) {
            trip.setNumberOfPeople(request.numberOfPeople());
        }
        if (request.travelStyle() != null) {
            trip.setTravelStyle(normalizeOptional(request.travelStyle()));
        }
        if (request.status() != null) {
            String normalizedStatus = normalizeStatus(request.status());
            if (normalizedStatus == null) {
                throw new BusinessValidationException("status", "Trạng thái chuyến đi không hợp lệ");
            }
            trip.setStatus(normalizedStatus);
        }
        trip.setStartDate(effectiveStart);
        trip.setEndDate(effectiveEnd);

        boolean rangeShortened = effectiveStart.isAfter(oldStart) || effectiveEnd.isBefore(oldEnd);
        long activitiesOutsideTripCount = rangeShortened
                ? countActivitiesOutsideRange(tripId, effectiveStart, effectiveEnd)
                : 0L;

        Trip savedTrip = tripRepository.save(trip);
        return toTripUpdateResponse(savedTrip, destinationName, resolvedTimezone, activitiesOutsideTripCount);
    }

    @Transactional(readOnly = true)
    public TripDetailResponse getTripDetail(Long userId, Long tripId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chuyến đi"));
        if (!trip.getUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập chuyến đi này");
        }

        DestinationSummaryDto destination = null;
        if (trip.getDestinationId() != null) {
            destination = destinationRepository.findById(trip.getDestinationId())
                    .map(row -> new DestinationSummaryDto(row.getId(), row.getName()))
                    .orElse(null);
        }
        String destinationName = destination != null ? destination.name() : null;
        long durationDays = ChronoUnit.DAYS.between(trip.getStartDate(), trip.getEndDate()) + 1;

        return new TripDetailResponse(
                trip.getId(),
                trip.getUserId(),
                trip.getDestinationId(),
                destinationName,
                trip.getName(),
                trip.getOrigin(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getBudget(),
                trip.getCurrency(),
                trip.getNumberOfPeople(),
                trip.getTravelStyle(),
                DEFAULT_TIMEZONE,
                trip.getStatus(),
                trip.getCreatedAt(),
                trip.getUpdatedAt(),
                durationDays,
                destination
        );
    }

    private long countActivitiesOutsideRange(Long tripId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime startBoundary = startDate.atStartOfDay();
        LocalDateTime endBoundary = endDate.plusDays(1).atStartOfDay();
        return tripRepository.countActivitiesOutsideDateRange(
                tripId,
                startDate,
                endDate,
                startBoundary,
                endBoundary
        );
    }

    private TripUpdateResponse toTripUpdateResponse(
            Trip trip,
            String destinationName,
            String timezone,
            long activitiesOutsideTripCount
    ) {
        return new TripUpdateResponse(
                trip.getId(),
                trip.getUserId(),
                trip.getDestinationId(),
                destinationName,
                trip.getName(),
                trip.getOrigin(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getBudget(),
                trip.getCurrency(),
                trip.getNumberOfPeople(),
                trip.getTravelStyle(),
                timezone,
                trip.getStatus(),
                trip.getCreatedAt(),
                trip.getUpdatedAt(),
                activitiesOutsideTripCount
        );
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new BusinessValidationException(
                    "status",
                    "Trạng thái chuyến đi không hợp lệ"
            );
        }
        return normalized;
    }

    // Batch lookup keeps the list query free of N+1 destination lookups.
    private Map<Long, String> loadDestinationNames(List<Trip> trips) {
        Set<Long> destinationIds = trips.stream()
                .map(Trip::getDestinationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (destinationIds.isEmpty()) {
            return Map.of();
        }
        return destinationRepository.findAllById(destinationIds).stream()
                .collect(Collectors.toMap(Destination::getId, Destination::getName, (existing, duplicate) -> existing));
    }

    private TripResponse toTripResponse(Trip trip, String destinationName, String timezone) {
        return new TripResponse(
                trip.getId(),
                trip.getUserId(),
                trip.getDestinationId(),
                destinationName,
                trip.getName(),
                trip.getOrigin(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getBudget(),
                trip.getCurrency(),
                trip.getNumberOfPeople(),
                trip.getTravelStyle(),
                timezone,
                trip.getStatus(),
                trip.getCreatedAt(),
                trip.getUpdatedAt()
        );
    }

    private String resolveDestinationName(Long destinationId) {
        if (destinationId == null) {
            return null;
        }
        return destinationRepository.findById(destinationId)
                .map(Destination::getName)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy điểm đến"));
    }

    private String resolveTimezone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return DEFAULT_TIMEZONE;
        }
        String trimmed = timezone.trim();
        try {
            return ZoneId.of(trimmed).getId();
        } catch (DateTimeException ex) {
            throw new BusinessValidationException("timezone", "BR-013: Múi giờ chuyến đi không hợp lệ");
        }
    }

    private String resolveCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return DEFAULT_CURRENCY;
        }
        return currency.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

