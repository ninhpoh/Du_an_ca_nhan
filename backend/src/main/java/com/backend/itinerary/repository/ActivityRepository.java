package com.backend.itinerary.repository;

import com.backend.itinerary.entity.Activity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findByItineraryDayIdOrderByStartTimeAsc(Long itineraryDayId);

    List<Activity> findByItineraryDayIdInOrderByStartTimeAscIdAsc(Collection<Long> itineraryDayIds);
}
