package com.backend.destination.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.ResourceNotFoundException;
import com.backend.destination.dto.DestinationDetailDto;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.entity.Place;
import com.backend.place.repository.PlaceRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DestinationServiceDetailTest {

    @Mock
    private DestinationRepository destinationRepository;

    @Mock
    private PlaceRepository placeRepository;

    @Mock
    private StadiaGeocodingClient stadiaGeocodingClient;

    private DestinationService destinationService;

    @BeforeEach
    void setUp() {
        destinationService = new DestinationService(
                destinationRepository,
                placeRepository,
                stadiaGeocodingClient
        );
    }

    private Place place(
            Long id,
            String name,
            String category,
            boolean isVerified,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        Place place = new Place();
        place.setId(id);
        place.setDestinationId(1L);
        place.setName(name);
        place.setCategory(category);
        place.setDescription("Mô tả " + name);
        place.setAddress("Địa chỉ " + name);
        place.setLatitude(latitude);
        place.setLongitude(longitude);
        place.setOpeningHours("08:00-17:00");
        place.setEstimatedCost(new BigDecimal("50000"));
        place.setIsVerified(isVerified);
        return place;
    }

    @Test
    void shouldReturnDestinationDetailWithPlaces() {
        Destination destination = new Destination();
        destination.setId(1L);
        destination.setName("Đà Nẵng");
        destination.setCountry("Việt Nam");
        destination.setRegion("Duyên hải Nam Trung Bộ");
        destination.setDescription("Thành phố biển miền Trung");
        destination.setImageUrl("https://example.com/da-nang.jpg");
        destination.setLatitude(new BigDecimal("16.0544068"));
        destination.setLongitude(new BigDecimal("108.2021667"));
        when(destinationRepository.findById(1L)).thenReturn(Optional.of(destination));
        when(placeRepository.findByDestinationIdOrderByIsVerifiedDescNameAsc(1L))
                .thenReturn(List.of(
                        place(
                                10L,
                                "Bãi biển Mỹ Khê",
                                "BEACH",
                                true,
                                new BigDecimal("16.0615000"),
                                new BigDecimal("108.2478000")
                        ),
                        place(
                                11L,
                                "Chợ đêm",
                                "SHOPPING",
                                false,
                                null,
                                null
                        )
                ));

        DestinationDetailDto detail = destinationService.getDetail(1L);

        assertThat(detail.id()).isEqualTo(1L);
        assertThat(detail.name()).isEqualTo("Đà Nẵng");
        assertThat(detail.country()).isEqualTo("Việt Nam");
        assertThat(detail.region()).isEqualTo("Duyên hải Nam Trung Bộ");
        assertThat(detail.description()).isEqualTo("Thành phố biển miền Trung");
        assertThat(detail.imageUrl()).isEqualTo("https://example.com/da-nang.jpg");
        assertThat(detail.latitude()).isEqualByComparingTo("16.0544068");
        assertThat(detail.longitude()).isEqualByComparingTo("108.2021667");
        assertThat(detail.places()).hasSize(2);

        assertThat(detail.places().get(0).id()).isEqualTo(10L);
        assertThat(detail.places().get(0).name()).isEqualTo("Bãi biển Mỹ Khê");
        assertThat(detail.places().get(0).category()).isEqualTo("BEACH");
        assertThat(detail.places().get(0).description()).isEqualTo("Mô tả Bãi biển Mỹ Khê");
        assertThat(detail.places().get(0).address()).isEqualTo("Địa chỉ Bãi biển Mỹ Khê");
        assertThat(detail.places().get(0).latitude()).isEqualByComparingTo("16.0615000");
        assertThat(detail.places().get(0).longitude()).isEqualByComparingTo("108.2478000");
        assertThat(detail.places().get(0).openingHours()).isEqualTo("08:00-17:00");
        assertThat(detail.places().get(0).estimatedCost()).isEqualByComparingTo("50000");
        assertThat(detail.places().get(0).isVerified()).isTrue();

        assertThat(detail.places().get(1).isVerified()).isFalse();
        assertThat(detail.places().get(1).latitude()).isNull();
        assertThat(detail.places().get(1).longitude()).isNull();

        verify(placeRepository).findByDestinationIdOrderByIsVerifiedDescNameAsc(1L);
    }

    @Test
    void shouldReturnDetailWithEmptyPlacesWhenNoPlacesExist() {
        Destination destination = new Destination();
        destination.setId(2L);
        destination.setName("Đà Lạt");
        when(destinationRepository.findById(2L)).thenReturn(Optional.of(destination));
        when(placeRepository.findByDestinationIdOrderByIsVerifiedDescNameAsc(2L))
                .thenReturn(List.of());

        DestinationDetailDto detail = destinationService.getDetail(2L);

        assertThat(detail.id()).isEqualTo(2L);
        assertThat(detail.places()).isEmpty();
    }

    @Test
    void shouldThrowResourceNotFoundWhenDestinationDoesNotExist() {
        when(destinationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> destinationService.getDetail(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy điểm đến");
    }

    @Test
    void shouldReturnPlacesOrderedVerifiedFirstWhenDestinationExists() {
        when(destinationRepository.existsById(1L)).thenReturn(true);
        when(placeRepository.findByDestinationIdOrderByIsVerifiedDescNameAsc(1L))
                .thenReturn(List.of(
                        place(10L, "Bãi biển Mỹ Khê", "BEACH", true,
                                new BigDecimal("16.0615000"), new BigDecimal("108.2478000")),
                        place(11L, "Chợ đêm", "SHOPPING", false, null, null)
                ));

        var places = destinationService.getPlacesByDestination(1L);

        assertThat(places).hasSize(2);
        assertThat(places.get(0).isVerified()).isTrue();
        assertThat(places.get(1).isVerified()).isFalse();
    }

    @Test
    void shouldThrowResourceNotFoundWhenGettingPlacesForUnknownDestination() {
        when(destinationRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> destinationService.getPlacesByDestination(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy điểm đến");
    }
}
