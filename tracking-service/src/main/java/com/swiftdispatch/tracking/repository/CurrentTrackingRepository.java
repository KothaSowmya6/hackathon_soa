package com.swiftdispatch.tracking.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.swiftdispatch.tracking.entity.CurrentTracking;

public interface CurrentTrackingRepository extends JpaRepository<CurrentTracking, Long> {
    Optional<CurrentTracking> findByTrackingNumber(String trackingNumber);
    boolean existsByTrackingNumber(String trackingNumber);
}
