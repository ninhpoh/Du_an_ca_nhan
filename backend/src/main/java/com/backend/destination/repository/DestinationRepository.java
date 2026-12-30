package com.backend.destination.repository;

import com.backend.destination.entity.Destination;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DestinationRepository extends JpaRepository<Destination, Long> {

    @Query("""
            SELECT d FROM Destination d
            WHERE (
                :q IS NULL
                OR LOWER(d.name) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(COALESCE(d.region, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(COALESCE(d.country, '')) LIKE LOWER(CONCAT('%', :q, '%'))
            )
            AND (
                :country IS NULL
                OR LOWER(COALESCE(d.country, '')) = LOWER(:country)
            )
            """)
    Page<Destination> searchByKeyword(
            @Param("q") String q,
            @Param("country") String country,
            Pageable pageable
    );
}
