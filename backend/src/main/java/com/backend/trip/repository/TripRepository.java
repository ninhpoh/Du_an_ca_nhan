package com.backend.trip.repository;

import com.backend.trip.entity.Trip;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TripRepository extends JpaRepository<Trip, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Trip t WHERE t.id = :tripId")
    Optional<Trip> findByIdForUpdate(@Param("tripId") Long tripId);

    Page<Trip> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Trip> findByUserIdOrderByUpdatedAtDesc(Long userId, Pageable pageable);

    Page<Trip> findByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, String status, Pageable pageable);

    // Itinerary/Activity entities do not exist yet, so count old activities outside the new
    // trip range directly on the schema tables.
    @Query(value = """
            SELECT COUNT(*)
            FROM activity a
            JOIN itinerary_day d ON a.itinerary_day_id = d.id
            JOIN itinerary i ON d.itinerary_id = i.id
            WHERE i.trip_id = :tripId
              AND (
                (d.date IS NOT NULL AND (d.date < :startDate OR d.date > :endDate))
                OR (d.date IS NULL AND (a.start_time < :startBoundary OR a.start_time >= :endBoundary))
              )
            """, nativeQuery = true)
    long countActivitiesOutsideDateRange(
            @Param("tripId") Long tripId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("startBoundary") LocalDateTime startBoundary,
            @Param("endBoundary") LocalDateTime endBoundary
    );
}
