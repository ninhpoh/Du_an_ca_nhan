package com.backend.place.repository;

import com.backend.place.entity.Place;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaceRepository extends JpaRepository<Place, Long> {

    List<Place> findByDestinationIdOrderByIsVerifiedDescNameAsc(Long destinationId);

    Optional<Place> findFirstByDestinationIdAndNameIgnoreCase(Long destinationId, String name);

    Optional<Place> findFirstByDestinationIdAndExternalRef(Long destinationId, String externalRef);
}
