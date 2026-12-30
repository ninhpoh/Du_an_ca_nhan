package com.backend.place.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.backend.destination.entity.Destination;
import com.backend.destination.repository.DestinationRepository;
import com.backend.place.entity.Place;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlaceRepositoryTest {

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private DestinationRepository destinationRepository;

    private Place savePlace(
            Long destinationId,
            String name,
            boolean isVerified,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        Place place = new Place();
        place.setDestinationId(destinationId);
        place.setName(name);
        place.setCategory("ATTRACTION");
        place.setDescription("Mô tả " + name);
        place.setAddress("Địa chỉ " + name);
        place.setLatitude(latitude);
        place.setLongitude(longitude);
        place.setOpeningHours("08:00-17:00");
        place.setEstimatedCost(new BigDecimal("50000"));
        place.setIsVerified(isVerified);
        return placeRepository.saveAndFlush(place);
    }

    @Test
    void shouldReturnPlacesByDestinationOrderedVerifiedFirstThenNameAsc() {
        Destination destination = new Destination();
        destination.setName("Test Destination For Places");
        destination.setCountry("Việt Nam");
        destination.setRegion("Test Region");
        destination = destinationRepository.saveAndFlush(destination);
        Long destinationId = destination.getId();

        Place verifiedZ = savePlace(
                destinationId,
                "Zebra Museum",
                true,
                new BigDecimal("16.1000000"),
                new BigDecimal("108.1000000")
        );
        Place verifiedA = savePlace(
                destinationId,
                "Alpha Beach",
                true,
                new BigDecimal("16.2000000"),
                new BigDecimal("108.2000000")
        );
        Place unverifiedA = savePlace(
                destinationId,
                "Aardvark Cafe",
                false,
                new BigDecimal("16.3000000"),
                new BigDecimal("108.3000000")
        );
        Place unverifiedM = savePlace(
                destinationId,
                "Middle Market",
                false,
                null,
                null
        );

        List<Place> results =
                placeRepository.findByDestinationIdOrderByIsVerifiedDescNameAsc(destinationId);

        assertThat(results)
                .extracting(Place::getName)
                .containsExactly(
                        "Alpha Beach",
                        "Zebra Museum",
                        "Aardvark Cafe",
                        "Middle Market"
                );
        assertThat(results)
                .extracting(Place::getId)
                .containsExactly(
                        verifiedA.getId(),
                        verifiedZ.getId(),
                        unverifiedA.getId(),
                        unverifiedM.getId()
                );
        assertThat(results)
                .extracting(Place::getIsVerified)
                .containsExactly(true, true, false, false);
    }

    @Test
    void shouldReturnEmptyListWhenDestinationHasNoPlaces() {
        List<Place> results = placeRepository
                .findByDestinationIdOrderByIsVerifiedDescNameAsc(Long.MAX_VALUE);

        assertThat(results).isEmpty();
    }

    @Test
    void shouldContainSeededPlacesFromMigration() {
        Destination daNang = destinationRepository.searchByKeyword(
                        "Đà Nẵng",
                        "Việt Nam",
                        org.springframework.data.domain.PageRequest.of(0, 10)
                )
                .getContent()
                .stream()
                .filter(d -> "Đà Nẵng".equals(d.getName()))
                .findFirst()
                .orElseThrow();

        List<Place> places =
                placeRepository.findByDestinationIdOrderByIsVerifiedDescNameAsc(daNang.getId());

        assertThat(places).isNotEmpty();
        assertThat(places).anySatisfy(place -> {
            assertThat(place.getDestinationId()).isEqualTo(daNang.getId());
            assertThat(place.getName()).isNotBlank();
            assertThat(place.getIsVerified()).isTrue();
        });
    }

    @Test
    void shouldFindPlaceByDestinationIdAndNameIgnoreCase() {
        Destination destination = new Destination();
        destination.setName("Lookup Test Destination");
        destination.setCountry("Việt Nam");
        destination = destinationRepository.saveAndFlush(destination);

        Place saved = savePlace(
                destination.getId(),
                "Cầu Rồng",
                true,
                new BigDecimal("16.0612000"),
                new BigDecimal("108.2270000")
        );

        var found = placeRepository.findFirstByDestinationIdAndNameIgnoreCase(
                destination.getId(),
                "cầu rồng"
        );

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
    }
}
