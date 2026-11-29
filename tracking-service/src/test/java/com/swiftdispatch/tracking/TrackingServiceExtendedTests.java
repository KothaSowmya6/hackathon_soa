package com.swiftdispatch.tracking;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.reactive.function.client.WebClient;

import com.swiftdispatch.tracking.dto.StatusUpdateRequest;
import com.swiftdispatch.tracking.dto.TrackingEventResponse;
import com.swiftdispatch.tracking.dto.TrackingResponse;
import com.swiftdispatch.tracking.entity.CurrentTracking;
import com.swiftdispatch.tracking.entity.TrackingEvent;
import com.swiftdispatch.tracking.event.ShipmentCreatedEvent;
import com.swiftdispatch.tracking.event.TrackingEventPublisher;
import com.swiftdispatch.tracking.event.TrackingUpdatedEvent;
import com.swiftdispatch.tracking.repository.CurrentTrackingRepository;
import com.swiftdispatch.tracking.repository.TrackingEventRepository;
import com.swiftdispatch.tracking.service.TrackingService;

@ExtendWith(MockitoExtension.class)
class TrackingServiceExtendedTests {

    @Mock
    private TrackingEventRepository trackingEventRepository;

    @Mock
    private CurrentTrackingRepository currentTrackingRepository;

    @Mock
    private TrackingEventPublisher eventPublisher;

    @InjectMocks
    private TrackingService trackingService;

    private CurrentTracking current;

    @BeforeEach
    void setUp() {
        current = new CurrentTracking(
                "SDTRK1001", 10L, 50L, "Vijayawada Hub", 16.5062, 80.6480,
                "Origin Facility", "BOOKED", "Booked", LocalDateTime.now(), LocalDateTime.now().plusDays(3)
        );
    }

    @Test
    @DisplayName("Duplicate tracking initialization is ignored idempotently")
    void initializeTracking_Duplicate_Ignored() {
        ShipmentCreatedEvent event = new ShipmentCreatedEvent(
                10L, "SDTRK1001", 50L, "S", "Vijayawada", "R", "Markapur",
                "Box", "BOOKED", LocalDateTime.now(), LocalDateTime.now().plusDays(3)
        );
        when(currentTrackingRepository.existsByTrackingNumber("SDTRK1001")).thenReturn(true);

        trackingService.initializeTracking(event);

        verify(currentTrackingRepository, never()).save(any());
        verify(trackingEventRepository, never()).save(any());
        verify(eventPublisher, never()).publishTrackingUpdated(any());
    }

    @Test
    @DisplayName("Tracking history returned in chronological order and customer ownership enforced")
    void getTrackingAndHistory_ChronologicalAndCustomerIsolation() {
        LocalDateTime t1 = LocalDateTime.now().minusHours(2);
        LocalDateTime t2 = LocalDateTime.now().minusHours(1);
        TrackingEvent e1 = new TrackingEvent("SDTRK1001", 10L, "Vijayawada", 16.5, 80.6, "Origin", "BOOKED", "Booked", t1, null);
        TrackingEvent e2 = new TrackingEvent("SDTRK1001", 10L, "Guntur", 16.3, 80.4, "Toll", "IN_TRANSIT", "Transit", t2, null);

        when(currentTrackingRepository.findByTrackingNumber("SDTRK1001")).thenReturn(Optional.of(current));
        when(trackingEventRepository.findByTrackingNumberOrderByEventTimeAsc("SDTRK1001")).thenReturn(List.of(e1, e2));

        // Same customer succeeds
        TrackingResponse res = trackingService.getTrackingDetails(" sdtrk1001 ", 50L, "CUSTOMER");
        assertEquals(2, res.getHistory().size());
        assertTrue(res.getHistory().get(0).getEventTime().isBefore(res.getHistory().get(1).getEventTime()));

        // Different customer rejected
        assertThrows(AccessDeniedException.class,
                () -> trackingService.getTrackingDetails("SDTRK1001", 99L, "CUSTOMER"));
        assertThrows(AccessDeniedException.class,
                () -> trackingService.getTrackingHistory("SDTRK1001", 99L, "CUSTOMER"));
        assertThrows(AccessDeniedException.class,
                () -> trackingService.getLatestEvent("SDTRK1001", 99L, "CUSTOMER"));

        // Delivery agent can access any tracking
        List<TrackingEventResponse> agentHist = trackingService.getTrackingHistory("SDTRK1001", 2L, "DELIVERY_AGENT");
        assertEquals(2, agentHist.size());
    }

    @Test
    @DisplayName("Missing or blank tracking number throws appropriate exception")
    void getTracking_MissingOrBlank_Throws() {
        assertThrows(IllegalArgumentException.class, () -> trackingService.getTrackingDetails("   ", null, null));

        when(currentTrackingRepository.findByTrackingNumber("SDMISSING")).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> trackingService.getTrackingDetails("SDMISSING", null, null));
        assertThrows(IllegalStateException.class, () -> trackingService.updateStatus("SDMISSING", new StatusUpdateRequest("IN_TRANSIT", "d")));
    }

    @Test
    @DisplayName("TrackingEventPublisher degrades gracefully when downstream services are offline")
    void trackingPublisher_GracefulDegradation() {
        TrackingEventPublisher pub = new TrackingEventPublisher(WebClient.builder());
        TrackingUpdatedEvent event = new TrackingUpdatedEvent(
                "SDTRK1001", 10L, 50L, "Guntur", 16.3, 80.4, "Toll", "IN_TRANSIT",
                "In transit", LocalDateTime.now(), LocalDateTime.now().plusDays(2)
        );
        assertDoesNotThrow(() -> pub.publishTrackingUpdated(event));
        assertDoesNotThrow(() -> pub.syncShipmentStatus("SDTRK1001", "IN_TRANSIT"));
    }
}
