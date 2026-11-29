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

import com.swiftdispatch.tracking.dto.LocationUpdateRequest;
import com.swiftdispatch.tracking.dto.StatusUpdateRequest;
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
public class TrackingServiceTests {

    @Mock
    private TrackingEventRepository trackingEventRepository;

    @Mock
    private CurrentTrackingRepository currentTrackingRepository;

    @Mock
    private TrackingEventPublisher eventPublisher;

    @InjectMocks
    private TrackingService trackingService;

    private CurrentTracking sampleCurrent;
    private TrackingEvent sampleEvent;

    @BeforeEach
    void setUp() {
        sampleCurrent = new CurrentTracking(
                "SDTEST12345", 101L, 1L, "Vijayawada Hub", 16.5062, 80.6480,
                "Origin Facility", "BOOKED", "Booking Confirmed", LocalDateTime.now(), LocalDateTime.now().plusDays(3)
        );
        sampleCurrent.setId(1L);

        sampleEvent = new TrackingEvent(
                "SDTEST12345", 101L, "Vijayawada Hub", 16.5062, 80.6480,
                "Origin Facility", "BOOKED", "Booking Confirmed", LocalDateTime.now(), LocalDateTime.now().plusDays(3)
        );
        sampleEvent.setId(1L);
    }

    @Test
    @DisplayName("Test 1: Initial Tracking Creation via ShipmentCreatedEvent")
    void testInitialTrackingCreation() {
        ShipmentCreatedEvent event = new ShipmentCreatedEvent(
                101L, "SDTEST12345", 1L, "Sender", "Vijayawada Hub",
                "Receiver", "Markapur", "Parcel", "BOOKED", LocalDateTime.now(), LocalDateTime.now().plusDays(3)
        );

        when(currentTrackingRepository.existsByTrackingNumber("SDTEST12345")).thenReturn(false);
        when(currentTrackingRepository.save(any(CurrentTracking.class))).thenReturn(sampleCurrent);
        when(trackingEventRepository.save(any(TrackingEvent.class))).thenReturn(sampleEvent);

        trackingService.initializeTracking(event);

        verify(currentTrackingRepository, times(1)).save(any(CurrentTracking.class));
        verify(trackingEventRepository, times(1)).save(any(TrackingEvent.class));
        verify(eventPublisher, times(1)).publishTrackingUpdated(any(TrackingUpdatedEvent.class));
    }

    @Test
    @DisplayName("Test 2: Valid GPS Location Update")
    void testValidLocationUpdate() {
        LocationUpdateRequest request = new LocationUpdateRequest(
                "Guntur Transit", 16.3067, 80.4365, "Guntur Toll", "IN_TRANSIT", "Vehicle passing toll");

        when(currentTrackingRepository.findByTrackingNumber("SDTEST12345")).thenReturn(Optional.of(sampleCurrent));
        when(currentTrackingRepository.save(any(CurrentTracking.class))).thenReturn(sampleCurrent);
        when(trackingEventRepository.save(any(TrackingEvent.class))).thenReturn(sampleEvent);
        when(trackingEventRepository.findByTrackingNumberOrderByEventTimeAsc("SDTEST12345")).thenReturn(List.of(sampleEvent));

        TrackingResponse response = trackingService.updateLocation("SDTEST12345", request);

        assertNotNull(response);
        assertEquals("SDTEST12345", response.getTrackingNumber());
        verify(eventPublisher, times(1)).publishTrackingUpdated(any(TrackingUpdatedEvent.class));
    }

    @Test
    @DisplayName("Test 3: Invalid GPS Coordinates Rejection")
    void testInvalidCoordinatesRejection() {
        // Latitude > 90
        LocationUpdateRequest invalidLat = new LocationUpdateRequest(
                "Invalid Location", 99.5, 80.0, "Checkpoint", "IN_TRANSIT", "Invalid");

        assertThrows(IllegalArgumentException.class, () ->
                trackingService.updateLocation("SDTEST12345", invalidLat)
        );

        // Longitude > 180
        LocationUpdateRequest invalidLon = new LocationUpdateRequest(
                "Invalid Location", 16.0, 195.0, "Checkpoint", "IN_TRANSIT", "Invalid");

        assertThrows(IllegalArgumentException.class, () ->
                trackingService.updateLocation("SDTEST12345", invalidLon)
        );
    }

    @Test
    @DisplayName("Test 4: Status Update")
    void testStatusUpdate() {
        StatusUpdateRequest request = new StatusUpdateRequest("OUT_FOR_DELIVERY", "Out with delivery agent");

        when(currentTrackingRepository.findByTrackingNumber("SDTEST12345")).thenReturn(Optional.of(sampleCurrent));
        when(currentTrackingRepository.save(any(CurrentTracking.class))).thenReturn(sampleCurrent);
        when(trackingEventRepository.save(any(TrackingEvent.class))).thenReturn(sampleEvent);
        when(trackingEventRepository.findByTrackingNumberOrderByEventTimeAsc("SDTEST12345")).thenReturn(List.of(sampleEvent));

        TrackingResponse response = trackingService.updateStatus("SDTEST12345", request);

        assertNotNull(response);
        assertEquals("SDTEST12345", response.getTrackingNumber());
        verify(eventPublisher, times(1)).publishTrackingUpdated(any(TrackingUpdatedEvent.class));
    }
}
