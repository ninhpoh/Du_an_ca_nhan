package com.backend.destination.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.backend.destination.entity.Destination;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DestinationRepositoryTest {

    @Autowired
    private DestinationRepository destinationRepository;

    private Destination saveDestination(
            String name,
            String country,
            String region,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        Destination destination = new Destination();
        destination.setName(name);
        destination.setCountry(country);
        destination.setRegion(region);
        destination.setDescription("Mô tả " + name);
        destination.setImageUrl("https://example.com/" + name + ".jpg");
        destination.setLatitude(latitude);
        destination.setLongitude(longitude);
        return destinationRepository.saveAndFlush(destination);
    }

    @Test
    void shouldMatchKeywordCaseInsensitiveAcrossNameRegionAndCountry() {
        Destination saved = saveDestination(
                "Testville Bay",
                "Testland",
                "Central Test Coast",
                new BigDecimal("16.1234567"),
                new BigDecimal("108.1234567")
        );

        Page<Destination> byName = destinationRepository.searchByKeyword(
                "testville bay",
                null,
                PageRequest.of(0, 10)
        );
        assertThat(byName.getContent())
                .extracting(Destination::getId)
                .contains(saved.getId());

        Page<Destination> byRegion = destinationRepository.searchByKeyword(
                "CENTRAL TEST COAST",
                null,
                PageRequest.of(0, 10)
        );
        assertThat(byRegion.getContent())
                .extracting(Destination::getId)
                .contains(saved.getId());

        Page<Destination> byCountry = destinationRepository.searchByKeyword(
                "testland",
                null,
                PageRequest.of(0, 10)
        );
        assertThat(byCountry.getContent())
                .extracting(Destination::getId)
                .contains(saved.getId());
    }

    @Test
    void shouldFilterByCountryAndPaginateResults() {
        Destination first = saveDestination(
                "Pagington One",
                "CountryA",
                "Region One",
                new BigDecimal("10.0000000"),
                new BigDecimal("106.0000000")
        );
        Destination second = saveDestination(
                "Pagington Two",
                "CountryA",
                "Region Two",
                new BigDecimal("10.1000000"),
                new BigDecimal("106.1000000")
        );
        saveDestination(
                "Pagington Three",
                "CountryB",
                "Region Three",
                new BigDecimal("11.0000000"),
                new BigDecimal("107.0000000")
        );

        Page<Destination> firstPage = destinationRepository.searchByKeyword(
                "pagington",
                "countrya",
                PageRequest.of(0, 1)
        );
        assertThat(firstPage.getTotalElements()).isEqualTo(2);
        assertThat(firstPage.getContent()).hasSize(1);

        Page<Destination> secondPage = destinationRepository.searchByKeyword(
                "pagington",
                "countrya",
                PageRequest.of(1, 1)
        );
        assertThat(secondPage.getContent()).hasSize(1);
        assertThat(secondPage.getContent().getFirst().getId())
                .isNotEqualTo(firstPage.getContent().getFirst().getId());
        assertThat(firstPage.getContent().getFirst().getId())
                .isIn(first.getId(), second.getId());
    }

    @Test
    void shouldContainSeededVietnamDestinationsFromMigration() {
        Page<Destination> results = destinationRepository.searchByKeyword(
                "Đà Nẵng",
                "Việt Nam",
                PageRequest.of(0, 10)
        );

        assertThat(results.getContent())
                .isNotEmpty()
                .extracting(Destination::getName)
                .contains("Đà Nẵng");
    }
}
