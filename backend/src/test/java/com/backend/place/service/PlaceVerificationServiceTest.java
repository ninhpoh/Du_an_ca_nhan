package com.backend.place.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.GeocodingException;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.config.StadiaGeocodingProperties;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.place.model.VerifiablePlace;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class PlaceVerificationServiceTest {

    @Mock
    private StadiaGeocodingClient geocodingClient;

    private PlaceVerificationService service;

    @BeforeEach
    void setUp() {
        StadiaGeocodingProperties properties = new StadiaGeocodingProperties();
        properties.setVerificationThresholdKm(2.0);
        service = new PlaceVerificationService(geocodingClient, properties);
    }

    @Test
    void shouldMarkPlaceVerifiedWhenGeocodedResultIsWithinThreshold() {
        VerifiablePlace place = new VerifiablePlace("Cầu Rồng", 16.0610, 108.2270, false);
        when(geocodingClient.search("Cầu Rồng, Đà Nẵng")).thenReturn(List.of(
                new PlaceSearchResultDto("Cầu Rồng", "Hải Châu, Đà Nẵng", 16.0611, 108.2275)
        ));

        boolean verified = service.verifyPlace(place, "Đà Nẵng");

        verify(geocodingClient).search("Cầu Rồng, Đà Nẵng");
        assertThat(verified).isTrue();
        assertThat(place.isVerified()).isTrue();
    }

    @Test
    void shouldKeepPlaceUnverifiedWhenGeocodedResultIsTooFar() {
        VerifiablePlace place = new VerifiablePlace("Bà Nà Hills", 16.0610, 108.2270, true);
        when(geocodingClient.search("Bà Nà Hills, Đà Nẵng")).thenReturn(List.of(
                new PlaceSearchResultDto("Bà Nà Hills", "Hòa Vang, Đà Nẵng", 15.9959, 107.9881)
        ));

        boolean verified = service.verifyPlace(place, "Đà Nẵng");

        assertThat(verified).isFalse();
        assertThat(place.isVerified()).isFalse();
    }

    @Test
    void shouldKeepPlaceUnverifiedWhenNoGeocodingResultsFound() {
        VerifiablePlace place = new VerifiablePlace("Quán bí mật", 16.0544, 108.2022, false);
        when(geocodingClient.search("Quán bí mật, Đà Nẵng")).thenReturn(List.of());

        boolean verified = service.verifyPlace(place, "Đà Nẵng");

        assertThat(verified).isFalse();
        assertThat(place.isVerified()).isFalse();
    }

    @Test
    void shouldNotBreakFlowAndKeepUnverifiedWhenStadiaThrows429OrTimeout() {
        VerifiablePlace place = new VerifiablePlace("Biển Mỹ Khê", 16.0596, 108.2468, false);
        when(geocodingClient.search("Biển Mỹ Khê, Đà Nẵng")).thenThrow(
                new GeocodingException(HttpStatus.TOO_MANY_REQUESTS, "Rate limited")
        );

        boolean verified = service.verifyPlace(place, "Đà Nẵng");

        assertThat(verified).isFalse();
        assertThat(place.isVerified()).isFalse();
    }
}
