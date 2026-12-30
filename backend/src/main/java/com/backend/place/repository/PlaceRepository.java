package com.backend.place.repository;

import com.backend.place.entity.Place;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaceRepository extends JpaRepository<Place, Long> {

    List<Place> findByDestinationIdOrderByIsVerifiedDescNameAsc(Long destinationId);
}
