package com.swiftdispatch.tracking;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.swiftdispatch.tracking.entity.CurrentTracking;
import com.swiftdispatch.tracking.entity.TrackingEvent;
import com.swiftdispatch.tracking.repository.CurrentTrackingRepository;
import com.swiftdispatch.tracking.repository.TrackingEventRepository;

@SpringBootTest
@Transactional
class TrackingRepositoryTests {

    @Autowired
    private CurrentTrackingRepository currentTrackingRepository;

    @Autowired
    private TrackingEventRepository trackingEventRepository;

    @Test
    @DisplayName("Save CurrentTracking and TrackingEvents in chronological order")
    void persistenceAndOrdering() {
        CurrentTracking ct1 = new CurrentTracking("SDREPO01", 1L, 5L, "Vijayawada", 16.5, 80.6,
                "Origin", "BOOKED", "Booked", LocalDateTime.now(), LocalDateTime.now().plusDays(3));
        currentTrackingRepository.saveAndFlush(ct1);
        assertTrue(currentTrackingRepository.existsByTrackingNumber("SDREPO01"));

        LocalDateTime t1 = LocalDateTime.now().minusMinutes(30);
        LocalDateTime t2 = LocalDateTime.now();
        trackingEventRepository.saveAndFlush(new TrackingEvent("SDREPO01", 1L, "Vijayawada", 16.5, 80.6, "Origin", "BOOKED", "Booked", t1, null));
        trackingEventRepository.saveAndFlush(new TrackingEvent("SDREPO01", 1L, "Guntur", 16.3, 80.4, "Toll", "IN_TRANSIT", "Transit", t2, null));

        List<TrackingEvent> asc = trackingEventRepository.findByTrackingNumberOrderByEventTimeAsc("SDREPO01");
        assertEquals(2, asc.size());
        assertEquals("BOOKED", asc.get(0).getShipmentStatus());
        assertEquals("IN_TRANSIT", asc.get(1).getShipmentStatus());
    }

    @Test
    @DisplayName("Duplicate trackingNumber in CurrentTracking violates unique constraint")
    void duplicateTrackingNumber_ThrowsException() {
        CurrentTracking ct1 = new CurrentTracking("SDREPODUP1", 1L, 5L, "Vijayawada", 16.5, 80.6,
                "Origin", "BOOKED", "Booked", LocalDateTime.now(), LocalDateTime.now().plusDays(3));
        currentTrackingRepository.saveAndFlush(ct1);

        CurrentTracking dup = new CurrentTracking("SDREPODUP1", 2L, 6L, "Guntur", 16.3, 80.4,
                "Toll", "IN_TRANSIT", "Dup", LocalDateTime.now(), null);
        assertThrows(DataIntegrityViolationException.class, () -> currentTrackingRepository.saveAndFlush(dup));
    }
}
