package com.backend.itinerary.repository;

import com.backend.itinerary.entity.ItineraryVersion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItineraryVersionRepository extends JpaRepository<ItineraryVersion, Long> {
}
