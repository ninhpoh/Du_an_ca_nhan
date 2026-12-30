package com.backend.destination.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.BusinessValidationException;
import com.backend.common.exception.GeocodingException;
import com.backend.destination.dto.DestinationSearchResponse;
import com.backend.destination.dto.DestinationSummaryDto;
import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.place.repository.PlaceRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class DestinationServiceTest {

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

    private Destination destination(Long id, String name, String country, String region) {
        Destination destination = new Destination();
        destination.setId(id);
        destination.setName(name);
        destination.setCountry(country);
        destination.setRegion(region);
        destination.setDescription("Mô tả " + name);
        destination.setImageUrl("https://example.com/" + id + ".jpg");
        destination.setLatitude(new BigDecimal("16.0544068"));
        destination.setLongitude(new BigDecimal("108.2021667"));
        return destination;
    }

    @Test
    void shouldReturnDbPageWithoutCallingStadiaWhenQueryIsBlank() {
        Page<Destination> page = new PageImpl<>(
                List.of(
                        destination(1L, "Đà Nẵng", "Việt Nam", "Duyên hải Nam Trung Bộ"),
                        destination(2L, "Hội An", "Việt Nam", "Duyên hải Nam Trung Bộ")
                ),
                PageRequest.of(0, 12),
                2
        );
        when(destinationRepository.searchByKeyword(isNull(), isNull(), any(Pageable.class)))
                .thenReturn(page);

        DestinationSearchResponse response = destinationService.search("   ", null, 0, 12);

        assertThat(response.items()).hasSize(2);
        assertThat(response.items()).allSatisfy(item -> {
            assertThat(item.source()).isEqualTo("CURATED");
            assertThat(item.id()).isNotNull();
        });
        assertThat(response.items().getFirst().name()).isEqualTo("Đà Nẵng");
        assertThat(response.items().getFirst().country()).isEqualTo("Việt Nam");
        assertThat(response.items().getFirst().region()).isEqualTo("Duyên hải Nam Trung Bộ");
        assertThat(response.items().getFirst().latitude()).isEqualByComparingTo("16.0544068");
        assertThat(response.items().getFirst().longitude()).isEqualByComparingTo("108.2021667");
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(12);
        assertThat(response.totalElements()).isEqualTo(2);
        assertThat(response.externalDegraded()).isFalse();
        verify(stadiaGeocodingClient, never()).search(anyString());
    }

    @Test
    void shouldMergeNonDuplicateStadiaResultsWhenQueryHasAtLeastTwoCharacters() {
        Page<Destination> page = new PageImpl<>(
                List.of(destination(1L, "Đà Nẵng", "Việt Nam", "Duyên hải Nam Trung Bộ")),
                PageRequest.of(0, 12),
                1
        );
        when(destinationRepository.searchByKeyword(eq("Đà Nẵng"), isNull(), any(Pageable.class)))
                .thenReturn(page);
        when(stadiaGeocodingClient.search("Đà Nẵng")).thenReturn(List.of(
                new PlaceSearchResultDto("Đà Nẵng", "Đà Nẵng, Việt Nam", 16.0544068, 108.2021667),
                new PlaceSearchResultDto("mỹ sơn", "Mỹ Sơn, Quảng Nam, Việt Nam", 15.7640, 108.1230),
                new PlaceSearchResultDto("Mỹ Sơn", "Trùng tên trong kết quả Stadia", 15.7641, 108.1231),
                new PlaceSearchResultDto("Hội An", "Hội An, Quảng Nam, Việt Nam", 15.8801, 108.3380)
        ));

        DestinationSearchResponse response = destinationService.search("  Đà Nẵng  ", null, 0, 12);

        assertThat(response.items()).hasSize(3);
        assertThat(response.items().get(0).source()).isEqualTo("CURATED");
        assertThat(response.items().get(0).id()).isEqualTo(1L);

        DestinationSummaryDto mayson = response.items().get(1);
        assertThat(mayson.name()).isEqualTo("mỹ sơn");
        assertThat(mayson.id()).isNull();
        assertThat(mayson.source()).isEqualTo("STADIA");
        assertThat(mayson.description()).isEqualTo("Mỹ Sơn, Quảng Nam, Việt Nam");
        assertThat(mayson.latitude()).isEqualByComparingTo("15.7640");
        assertThat(mayson.longitude()).isEqualByComparingTo("108.1230");

        assertThat(response.items().get(2).name()).isEqualTo("Hội An");
        assertThat(response.items().get(2).source()).isEqualTo("STADIA");
        assertThat(response.totalElements()).isEqualTo(3);
        assertThat(response.externalDegraded()).isFalse();
    }

    @Test
    void shouldReturnDbResultsWithExternalDegradedWhenStadiaThrowsGeocodingException() {
        Page<Destination> page = new PageImpl<>(
                List.of(destination(1L, "Đà Nẵng", "Việt Nam", "Duyên hải Nam Trung Bộ")),
                PageRequest.of(0, 12),
                1
        );
        when(destinationRepository.searchByKeyword(eq("Đà Nẵng"), isNull(), any(Pageable.class)))
                .thenReturn(page);
        when(stadiaGeocodingClient.search("Đà Nẵng")).thenThrow(
                new GeocodingException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Không thể kết nối tới dịch vụ bản đồ, vui lòng thử lại sau"
                )
        );

        DestinationSearchResponse response = destinationService.search("Đà Nẵng", null, 0, 12);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().name()).isEqualTo("Đà Nẵng");
        assertThat(response.items().getFirst().source()).isEqualTo("CURATED");
        assertThat(response.externalDegraded()).isTrue();
        assertThat(response.totalElements()).isEqualTo(1);
    }

    @Test
    void shouldSkipStadiaWhenQueryHasOneCharacter() {
        Page<Destination> page = new PageImpl<>(List.of(), PageRequest.of(0, 12), 0);
        when(destinationRepository.searchByKeyword(eq("Đ"), isNull(), any(Pageable.class)))
                .thenReturn(page);

        DestinationSearchResponse response = destinationService.search("Đ", null, 0, 12);

        assertThat(response.items()).isEmpty();
        assertThat(response.externalDegraded()).isFalse();
        verify(stadiaGeocodingClient, never()).search(anyString());
    }

    @Test
    void shouldSkipStadiaWhenDbPageIsAlreadyFull() {
        Page<Destination> page = new PageImpl<>(
                List.of(destination(1L, "Đà Nẵng", "Việt Nam", "Duyên hải Nam Trung Bộ")),
                PageRequest.of(0, 1),
                1
        );
        when(destinationRepository.searchByKeyword(eq("Đà Nẵng"), isNull(), any(Pageable.class)))
                .thenReturn(page);

        DestinationSearchResponse response = destinationService.search("Đà Nẵng", null, 0, 1);

        assertThat(response.items()).hasSize(1);
        verify(stadiaGeocodingClient, never()).search(anyString());
    }

    @Test
    void shouldFilterByCountryAndPassNormalizedParamsToRepository() {
        Page<Destination> page = new PageImpl<>(
                List.of(destination(1L, "Đà Nẵng", "Việt Nam", "Duyên hải Nam Trung Bộ")),
                PageRequest.of(0, 12),
                1
        );
        when(destinationRepository.searchByKeyword(eq("Đà"), eq("Việt Nam"), any(Pageable.class)))
                .thenReturn(page);
        when(stadiaGeocodingClient.search("Đà")).thenReturn(List.of());

        DestinationSearchResponse response = destinationService.search(
                "  Đà  ",
                "  Việt Nam  ",
                0,
                12
        );

        assertThat(response.items()).hasSize(1);
        assertThat(response.externalDegraded()).isFalse();
    }

    @Test
    void shouldSkipStadiaWhenCountryFilterOutsideVietnam() {
        Page<Destination> page = new PageImpl<>(
                List.of(destination(1L, "Bangkok", "Thái Lan", "Trung Bộ Thái Lan")),
                PageRequest.of(0, 12),
                1
        );
        when(destinationRepository.searchByKeyword(eq("Bangkok"), eq("Thái Lan"), any(Pageable.class)))
                .thenReturn(page);

        DestinationSearchResponse response = destinationService.search("Bangkok", "Thái Lan", 0, 12);

        assertThat(response.items()).hasSize(1);
        verify(stadiaGeocodingClient, never()).search(anyString());
    }

    @Test
    void shouldRejectInvalidPaginationParams() {
        assertThatThrownBy(() -> destinationService.search("Đà Nẵng", null, -1, 12))
                .isInstanceOf(BusinessValidationException.class);
        assertThatThrownBy(() -> destinationService.search("Đà Nẵng", null, 0, 0))
                .isInstanceOf(BusinessValidationException.class);
        assertThatThrownBy(() -> destinationService.search("Đà Nẵng", null, 0, 51))
                .isInstanceOf(BusinessValidationException.class);
    }
}
