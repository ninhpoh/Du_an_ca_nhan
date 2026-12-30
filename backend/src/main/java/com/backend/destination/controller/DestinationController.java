package com.backend.destination.controller;

import com.backend.destination.dto.DestinationDetailDto;
import com.backend.destination.dto.DestinationSearchResponse;
import com.backend.destination.dto.PlaceSummaryDto;
import com.backend.destination.service.DestinationService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/destinations")
public class DestinationController {

    private final DestinationService destinationService;

    public DestinationController(DestinationService destinationService) {
        this.destinationService = destinationService;
    }

    @GetMapping
    public DestinationSearchResponse searchDestinations(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "country", required = false) String country,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0")
            int page,
            @RequestParam(name = "size", defaultValue = "12")
            @Min(value = 1, message = "Kích thước trang phải từ 1 đến 50")
            @Max(value = 50, message = "Kích thước trang phải từ 1 đến 50")
            int size
    ) {
        return destinationService.search(q, country, page, size);
    }

    @GetMapping("/{id}")
    public DestinationDetailDto getDestinationDetail(@PathVariable("id") Long id) {
        return destinationService.getDetail(id);
    }

    @GetMapping("/{destinationId}/places")
    public List<PlaceSummaryDto> getDestinationPlaces(
            @PathVariable("destinationId") Long destinationId
    ) {
        return destinationService.getPlacesByDestination(destinationId);
    }
}
