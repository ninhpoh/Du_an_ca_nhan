package com.backend.place.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.common.exception.GeocodingException;
import com.backend.place.client.StadiaGeocodingClient;
import com.backend.place.dto.PlaceSearchResultDto;
import com.backend.place.entity.Place;
import com.backend.place.model.VerifiablePlace;
import com.backend.place.repository.PlaceRepository;
import com.backend.place.service.PlacePersistenceService.AiPlaceCandidate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class PlacePersistenceServiceTest {

    @Mock
    private PlaceRepository placeRepository;

    @Mock
    private PlaceVerificationService placeVerificationService;

    @Mock
    private StadiaGeocodingClient stadiaGeocodingClient;

    private PlacePersistenceService service;

    @BeforeEach
    void setUp() {
        service = new PlacePersistenceService(
                placeRepository,
                placeVerificationService,
                stadiaGeocodingClient
        );
    }

    @Test
    void shouldPersistVerifiedPlaceAndNormalizeCoordinatesFromStadiaMatch() {
        AiPlaceCandidate candidate = new AiPlaceCandidate(
                "Cầu Rồng",
                "ATTRACTION",
                null,
                16.0610,
                108.2270,
                BigDecimal.ZERO
        );
        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Cầu Rồng"))
                .thenReturn(Optional.empty());
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenAnswer(invocation -> {
                    VerifiablePlace vp = invocation.getArgument(0);
                    vp.setVerified(true);
                    return true;
                });
        when(stadiaGeocodingClient.search("Cầu Rồng, Đà Nẵng")).thenReturn(List.of(
                new PlaceSearchResultDto(
                        "Cầu Rồng",
                        "Cầu Rồng, Hải Châu, Đà Nẵng",
                        16.0612,
                        108.2275
                )
        ));
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> {
            Place p = invocation.getArgument(0);
            p.setId(101L);
            return p;
        });

        Place saved = service.resolveOrCreatePlace(5L, "Đà Nẵng", candidate);

        assertThat(saved.getId()).isEqualTo(101L);
        assertThat(saved.getDestinationId()).isEqualTo(5L);
        assertThat(saved.getName()).isEqualTo("Cầu Rồng");
        assertThat(saved.getIsVerified()).isTrue();
        assertThat(saved.getAddress()).isEqualTo("Cầu Rồng, Hải Châu, Đà Nẵng");
        assertThat(saved.getLatitude()).isEqualByComparingTo("16.0612000");
        assertThat(saved.getLongitude()).isEqualByComparingTo("108.2275000");
        verify(placeRepository).save(any(Place.class));
    }

    @Test
    void shouldPersistUnverifiedPlaceWhenVerificationReturnsFalse() {
        AiPlaceCandidate candidate = new AiPlaceCandidate(
                "Quán Ảo Không Tồn Tại",
                "FOOD",
                "Đà Nẵng",
                16.0500,
                108.2100,
                new BigDecimal("150000")
        );
        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Quán Ảo Không Tồn Tại"))
                .thenReturn(Optional.empty());
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenReturn(false);
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> {
            Place p = invocation.getArgument(0);
            p.setId(102L);
            return p;
        });

        Place saved = service.resolveOrCreatePlace(5L, "Đà Nẵng", candidate);

        assertThat(saved.getId()).isEqualTo(102L);
        assertThat(saved.getIsVerified()).isFalse();
        assertThat(saved.getEstimatedCost()).isEqualByComparingTo("150000.00");
        verify(stadiaGeocodingClient, never()).search(any());
    }

    @Test
    void shouldNotBreakFlowAndPersistUnverifiedWhenStadiaThrowsErr007() {
        AiPlaceCandidate candidate = new AiPlaceCandidate(
                "Biển Mỹ Khê",
                "BEACH",
                "Võ Nguyên Giáp",
                16.0596,
                108.2468,
                BigDecimal.ZERO
        );
        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Biển Mỹ Khê"))
                .thenReturn(Optional.empty());
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenThrow(new GeocodingException(HttpStatus.TOO_MANY_REQUESTS, "Rate limited"));
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> {
            Place p = invocation.getArgument(0);
            p.setId(103L);
            return p;
        });

        Place saved = service.resolveOrCreatePlace(5L, "Đà Nẵng", candidate);

        assertThat(saved.getId()).isEqualTo(103L);
        assertThat(saved.getIsVerified()).isFalse();
        assertThat(saved.getLatitude()).isEqualByComparingTo("16.0596000");
        assertThat(saved.getLongitude()).isEqualByComparingTo("108.2468000");
    }

    @Test
    void shouldNotBreakFlowWhenStadiaFollowUpSearchThrowsErr007AfterVerifyTrue() {
        AiPlaceCandidate candidate = new AiPlaceCandidate(
                "Chùa Linh Ứng",
                "ATTRACTION",
                "Sơn Trà",
                16.1002,
                108.2776,
                BigDecimal.ZERO
        );
        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Chùa Linh Ứng"))
                .thenReturn(Optional.empty());
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenReturn(true);
        when(stadiaGeocodingClient.search("Chùa Linh Ứng, Đà Nẵng"))
                .thenThrow(new GeocodingException(HttpStatus.GATEWAY_TIMEOUT, "Timeout"));
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> {
            Place p = invocation.getArgument(0);
            p.setId(104L);
            return p;
        });

        Place saved = service.resolveOrCreatePlace(5L, "Đà Nẵng", candidate);

        assertThat(saved.getId()).isEqualTo(104L);
        assertThat(saved.getIsVerified()).isTrue();
        assertThat(saved.getAddress()).isEqualTo("Sơn Trà");
    }

    @Test
    void shouldReuseExistingPlaceWithoutDuplicatingWhenNameMatches() {
        Place existing = new Place();
        existing.setId(77L);
        existing.setDestinationId(5L);
        existing.setName("Cầu Rồng");
        existing.setIsVerified(true);

        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "cầu rồng"))
                .thenReturn(Optional.of(existing));

        Place resolved = service.resolveOrCreatePlace(
                5L,
                "Đà Nẵng",
                new AiPlaceCandidate("  cầu   rồng ", "ATTRACTION", null, 16.0611, 108.2275, BigDecimal.ZERO)
        );

        assertThat(resolved.getId()).isEqualTo(77L);
        assertThat(resolved.getIsVerified()).isTrue();
        verify(placeRepository, never()).save(any());
        verify(placeVerificationService, never()).verifyPlace(any(), any());
    }

    @Test
    void shouldUpgradeExistingUnverifiedPlaceWhenVerificationSucceedsLater() {
        Place existing = new Place();
        existing.setId(88L);
        existing.setDestinationId(5L);
        existing.setName("Bảo tàng Chăm");
        existing.setIsVerified(false);

        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Bảo tàng Chăm"))
                .thenReturn(Optional.of(existing));
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenReturn(true);
        when(stadiaGeocodingClient.search("Bảo tàng Chăm, Đà Nẵng")).thenReturn(List.of());
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Place resolved = service.resolveOrCreatePlace(
                5L,
                "Đà Nẵng",
                new AiPlaceCandidate("Bảo tàng Chăm", "MUSEUM", "Số 2 đường 2/9", 16.0606, 108.2235, BigDecimal.ZERO)
        );

        ArgumentCaptor<Place> captor = ArgumentCaptor.forClass(Place.class);
        verify(placeRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(88L);
        assertThat(resolved.getIsVerified()).isTrue();
        assertThat(resolved.getAddress()).isEqualTo("Số 2 đường 2/9");
    }

    @Test
    void shouldReturnTransientPlaceWithoutSavingWhenDestinationIdIsNull() {
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenReturn(true);
        when(stadiaGeocodingClient.search("Cầu Rồng, Đà Nẵng")).thenReturn(List.of());

        Place resolved = service.resolveOrCreatePlace(
                null,
                "Đà Nẵng",
                new AiPlaceCandidate("Cầu Rồng", "ATTRACTION", null, 16.0611, 108.2275, BigDecimal.ZERO)
        );

        assertThat(resolved.getId()).isNull();
        assertThat(resolved.getIsVerified()).isTrue();
        verify(placeRepository, never()).save(any());
    }

    @Test
    void shouldPreferStadiaAddressOverRawCandidateAddressWhenVerified() {
        AiPlaceCandidate candidate = new AiPlaceCandidate(
                "Cầu Rồng",
                "ATTRACTION",
                "Cầu Rồng",
                16.0610,
                108.2270,
                BigDecimal.ZERO
        );
        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Cầu Rồng"))
                .thenReturn(Optional.empty());
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenReturn(true);
        when(stadiaGeocodingClient.search("Cầu Rồng, Đà Nẵng")).thenReturn(List.of(
                new PlaceSearchResultDto(
                        "Cầu Rồng",
                        "Cầu Rồng, Hải Châu, Đà Nẵng",
                        16.0612,
                        108.2275
                )
        ));
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Place saved = service.resolveOrCreatePlace(5L, "Đà Nẵng", candidate);

        assertThat(saved.getIsVerified()).isTrue();
        assertThat(saved.getAddress()).isEqualTo("Cầu Rồng, Hải Châu, Đà Nẵng");
    }

    @Test
    void shouldOverwriteInaccurateCoordinatesWhenUpgradingUnverifiedPlaceWithStadiaMatch() {
        Place existing = new Place();
        existing.setId(89L);
        existing.setDestinationId(5L);
        existing.setName("Cầu Rồng");
        existing.setAddress("Địa chỉ cũ chưa chuẩn");
        existing.setLatitude(new BigDecimal("16.0000000"));
        existing.setLongitude(new BigDecimal("108.0000000"));
        existing.setIsVerified(false);

        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Cầu Rồng"))
                .thenReturn(Optional.of(existing));
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenReturn(true);
        when(stadiaGeocodingClient.search("Cầu Rồng, Đà Nẵng")).thenReturn(List.of(
                new PlaceSearchResultDto(
                        "Cầu Rồng",
                        "Cầu Rồng, Hải Châu, Đà Nẵng",
                        16.0612,
                        108.2275
                )
        ));
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Place upgraded = service.resolveOrCreatePlace(
                5L,
                "Đà Nẵng",
                new AiPlaceCandidate("Cầu Rồng", "ATTRACTION", "Cầu Rồng", 16.0610, 108.2270, BigDecimal.ZERO)
        );

        assertThat(upgraded.getIsVerified()).isTrue();
        assertThat(upgraded.getLatitude()).isEqualByComparingTo("16.0612000");
        assertThat(upgraded.getLongitude()).isEqualByComparingTo("108.2275000");
        assertThat(upgraded.getAddress()).isEqualTo("Cầu Rồng, Hải Châu, Đà Nẵng");
    }

    @Test
    void shouldDiscardOutOfRangeCoordinatesWithoutThrowingDecimalOverflow() {
        AiPlaceCandidate candidate = new AiPlaceCandidate(
                "Địa điểm lỗi tọa độ",
                "ATTRACTION",
                "Đà Nẵng",
                1234.5,
                -999.0,
                BigDecimal.ZERO
        );
        when(placeRepository.findFirstByDestinationIdAndNameIgnoreCase(5L, "Địa điểm lỗi tọa độ"))
                .thenReturn(Optional.empty());
        when(placeVerificationService.verifyPlace(any(VerifiablePlace.class), eq("Đà Nẵng")))
                .thenReturn(false);
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Place saved = service.resolveOrCreatePlace(5L, "Đà Nẵng", candidate);

        assertThat(saved.getIsVerified()).isFalse();
        assertThat(saved.getLatitude()).isNull();
        assertThat(saved.getLongitude()).isNull();
    }
}
