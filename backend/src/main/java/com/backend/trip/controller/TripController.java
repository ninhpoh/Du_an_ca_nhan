package com.backend.trip.controller;

import com.backend.security.JwtPrincipal;
import com.backend.trip.dto.CreateTripRequest;
import com.backend.trip.dto.TripDetailResponse;
import com.backend.trip.dto.TripPageResponse;
import com.backend.trip.dto.TripResponse;
import com.backend.trip.dto.TripUpdateResponse;
import com.backend.trip.dto.UpdateTripRequest;
import com.backend.trip.service.TripService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @GetMapping
    public TripPageResponse listTrips(
            @AuthenticationPrincipal JwtPrincipal principal,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0")
            int page,
            @RequestParam(name = "size", defaultValue = "12")
            @Min(value = 1, message = "Kích thước trang phải từ 1 đến 50")
            @Max(value = 50, message = "Kích thước trang phải từ 1 đến 50")
            int size
    ) {
        return tripService.listTrips(principal.userId(), status, page, size);
    }

    @GetMapping("/{id}")
    public TripDetailResponse getTripDetail(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("id") Long id
    ) {
        return tripService.getTripDetail(principal.userId(), id);
    }

    @PatchMapping("/{id}")
    public TripUpdateResponse updateTrip(
            @AuthenticationPrincipal JwtPrincipal principal,
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateTripRequest request
    ) {
        return tripService.updateTrip(principal.userId(), id, request);
    }

    @PostMapping
    public ResponseEntity<TripResponse> createTrip(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Valid @RequestBody CreateTripRequest request
    ) {
        TripResponse created = tripService.createTrip(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
