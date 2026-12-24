package com.backend.place.controller;

import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.dto.PlaceSearchResultDto;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/places")
public class PlaceController {

    private final StadiaGeocodingClient stadiaGeocodingClient;

    public PlaceController(StadiaGeocodingClient stadiaGeocodingClient) {
        this.stadiaGeocodingClient = stadiaGeocodingClient;
    }

    @GetMapping("/search")
    public List<PlaceSearchResultDto> searchPlaces(
            @RequestParam("q")
            @NotBlank(message = "Từ khóa tìm kiếm (q) không được để trống")
            String query
    ) {
        return stadiaGeocodingClient.search(query);
    }
}
