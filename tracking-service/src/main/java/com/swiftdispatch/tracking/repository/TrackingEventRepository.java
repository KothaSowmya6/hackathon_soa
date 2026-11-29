package com.swiftdispatch.tracking.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.swiftdispatch.tracking.entity.TrackingEvent;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {

    List<TrackingEvent> findByTrackingNumberOrderByEventTimeAsc(String trackingNumber);

    List<TrackingEvent> findByTrackingNumberOrderByEventTimeDesc(String trackingNumber);

    Optional<TrackingEvent> findFirstByTrackingNumberOrderByEventTimeDesc(String trackingNumber);
}
