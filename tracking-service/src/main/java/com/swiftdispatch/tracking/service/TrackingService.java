package com.swiftdispatch.tracking.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.swiftdispatch.tracking.dto.*;
import com.swiftdispatch.tracking.entity.CurrentTracking;
import com.swiftdispatch.tracking.entity.TrackingEvent;
import com.swiftdispatch.tracking.event.ShipmentCreatedEvent;
import com.swiftdispatch.tracking.event.TrackingEventPublisher;
import com.swiftdispatch.tracking.event.TrackingUpdatedEvent;
import com.swiftdispatch.tracking.repository.CurrentTrackingRepository;
import com.swiftdispatch.tracking.repository.TrackingEventRepository;

@Service
public class TrackingService {

    private static final Logger log = LoggerFactory.getLogger(TrackingService.class);

    private final TrackingEventRepository trackingEventRepository;
    private final CurrentTrackingRepository currentTrackingRepository;
    private final TrackingEventPublisher eventPublisher;

    @Value("${simulation.step.delay-ms:3000}")
    private long simulationStepDelayMs;

    public TrackingService(TrackingEventRepository trackingEventRepository,
                           CurrentTrackingRepository currentTrackingRepository,
                           TrackingEventPublisher eventPublisher) {
        this.trackingEventRepository = trackingEventRepository;
        this.currentTrackingRepository = currentTrackingRepository;
        this.eventPublisher = eventPublisher;
    }

    // Initialize tracking on ShipmentCreated
    @Transactional
    public void initializeTracking(ShipmentCreatedEvent event) {
        String trackingNumber = event.getTrackingNumber();
        if (currentTrackingRepository.existsByTrackingNumber(trackingNumber)) {
            log.warn("Tracking record already initialized for trackingNumber: {}", trackingNumber);
            return;
        }

        double defaultLat = 16.5062; // Vijayawada Hub
        double defaultLon = 80.6480;
        String defaultLocation = (event.getSenderAddress() != null && !event.getSenderAddress().isBlank())
                ? event.getSenderAddress()
                : "Vijayawada Central Logistics Hub";
        String defaultStatus = "BOOKED";

        CurrentTracking current = new CurrentTracking(
                trackingNumber,
                event.getShipmentId(),
                event.getCustomerId(),
                defaultLocation,
                defaultLat,
                defaultLon,
                "Origin Facility (" + defaultLocation + ")",
                defaultStatus,
                "Shipment booking confirmed. Package registered in system.",
                LocalDateTime.now(),
                event.getEstimatedDelivery()
        );
        currentTrackingRepository.save(current);

        TrackingEvent initialEvent = new TrackingEvent(
                trackingNumber,
                event.getShipmentId(),
                defaultLocation,
                defaultLat,
                defaultLon,
                "Origin Facility",
                defaultStatus,
                "Shipment booked and initial record created.",
                LocalDateTime.now(),
                event.getEstimatedDelivery()
        );
        trackingEventRepository.save(initialEvent);

        log.info("Initialized tracking for: {}", trackingNumber);

        // Notify downstream notification-service
        TrackingUpdatedEvent updateEvent = new TrackingUpdatedEvent(
                trackingNumber,
                event.getShipmentId(),
                event.getCustomerId(),
                defaultLocation,
                defaultLat,
                defaultLon,
                "Origin Facility",
                defaultStatus,
                "Shipment booked successfully.",
                LocalDateTime.now(),
                event.getEstimatedDelivery()
        );
        eventPublisher.publishTrackingUpdated(updateEvent);
    }

    // Update location (GPS or Agent checkpoint)
    @Transactional
    public TrackingResponse updateLocation(String trackingNumber, LocationUpdateRequest request) {
        validateCoordinates(request.getLatitude(), request.getLongitude());

        CurrentTracking current = currentTrackingRepository.findByTrackingNumber(trackingNumber)
                .orElseGet(() -> {
                    CurrentTracking created = new CurrentTracking();
                    created.setTrackingNumber(trackingNumber);
                    return created;
                });

        current.setCurrentLocation(request.getLocation());
        current.setLatitude(request.getLatitude());
        current.setLongitude(request.getLongitude());
        if (request.getCheckpoint() != null && !request.getCheckpoint().isBlank()) {
            current.setCheckpoint(request.getCheckpoint());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            current.setShipmentStatus(request.getStatus().toUpperCase());
        } else if (current.getShipmentStatus() == null) {
            current.setShipmentStatus("IN_TRANSIT");
        }
        if (request.getDescription() != null) {
            current.setDescription(request.getDescription());
        }
        current.setLastUpdated(LocalDateTime.now());
        CurrentTracking saved = currentTrackingRepository.save(current);

        // Record history event
        TrackingEvent event = new TrackingEvent(
                trackingNumber,
                saved.getShipmentId(),
                request.getLocation(),
                request.getLatitude(),
                request.getLongitude(),
                request.getCheckpoint(),
                saved.getShipmentStatus(),
                request.getDescription() != null ? request.getDescription() : "Location updated to " + request.getLocation(),
                LocalDateTime.now(),
                saved.getEstimatedArrival()
        );
        trackingEventRepository.save(event);

        // Publish event to RabbitMQ
        TrackingUpdatedEvent trackingUpdated = new TrackingUpdatedEvent(
                trackingNumber,
                saved.getShipmentId(),
                saved.getCustomerId(),
                saved.getCurrentLocation(),
                saved.getLatitude(),
                saved.getLongitude(),
                saved.getCheckpoint(),
                saved.getShipmentStatus(),
                saved.getDescription(),
                saved.getLastUpdated(),
                saved.getEstimatedArrival()
        );
        eventPublisher.publishTrackingUpdated(trackingUpdated);
        eventPublisher.syncShipmentStatus(trackingNumber, saved.getShipmentStatus());

        return getTrackingDetails(trackingNumber);
    }

    // Update status
    @Transactional
    public TrackingResponse updateStatus(String trackingNumber, StatusUpdateRequest request) {
        CurrentTracking current = currentTrackingRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new IllegalStateException("Tracking not found for: " + trackingNumber));

        String newStatus = request.getStatus().trim().toUpperCase();
        current.setShipmentStatus(newStatus);
        if (request.getDescription() != null) {
            current.setDescription(request.getDescription());
        }
        current.setLastUpdated(LocalDateTime.now());
        CurrentTracking saved = currentTrackingRepository.save(current);

        TrackingEvent event = new TrackingEvent(
                trackingNumber,
                saved.getShipmentId(),
                saved.getCurrentLocation(),
                saved.getLatitude(),
                saved.getLongitude(),
                saved.getCheckpoint(),
                newStatus,
                request.getDescription() != null ? request.getDescription() : "Status updated to " + newStatus,
                LocalDateTime.now(),
                saved.getEstimatedArrival()
        );
        trackingEventRepository.save(event);

        TrackingUpdatedEvent trackingUpdated = new TrackingUpdatedEvent(
                trackingNumber,
                saved.getShipmentId(),
                saved.getCustomerId(),
                saved.getCurrentLocation(),
                saved.getLatitude(),
                saved.getLongitude(),
                saved.getCheckpoint(),
                newStatus,
                current.getDescription(),
                saved.getLastUpdated(),
                saved.getEstimatedArrival()
        );
        eventPublisher.publishTrackingUpdated(trackingUpdated);
        eventPublisher.syncShipmentStatus(trackingNumber, saved.getShipmentStatus());

        return getTrackingDetails(trackingNumber);
    }

    // Get combined tracking and history
    public TrackingResponse getTrackingDetails(String trackingNumber) {
        return getTrackingDetails(trackingNumber, null, null);
    }

    public TrackingResponse getTrackingDetails(String trackingNumber, Long currentUserId, String role) {
        String normalized = normalizeTrackingNumber(trackingNumber);
        CurrentTracking current = currentTrackingRepository.findByTrackingNumber(normalized)
                .orElseThrow(() -> new IllegalStateException("No tracking record found for: " + normalized));

        validateCustomerAccess(current, currentUserId, role);

        List<TrackingEventResponse> history = trackingEventRepository
                .findByTrackingNumberOrderByEventTimeAsc(normalized)
                .stream()
                .map(this::mapEventToResponse)
                .collect(Collectors.toList());

        TrackingResponse response = new TrackingResponse();
        response.setTrackingNumber(current.getTrackingNumber());
        response.setShipmentId(current.getShipmentId());
        response.setCustomerId(current.getCustomerId());
        response.setCurrentLocation(current.getCurrentLocation());
        response.setLatitude(current.getLatitude());
        response.setLongitude(current.getLongitude());
        response.setCheckpoint(current.getCheckpoint());
        response.setShipmentStatus(current.getShipmentStatus());
        response.setDescription(current.getDescription());
        response.setLastUpdated(current.getLastUpdated());
        response.setEstimatedArrival(current.getEstimatedArrival());
        response.setHistory(history);
        return response;
    }

    // Get history list
    public List<TrackingEventResponse> getTrackingHistory(String trackingNumber) {
        return getTrackingHistory(trackingNumber, null, null);
    }

    public List<TrackingEventResponse> getTrackingHistory(String trackingNumber, Long currentUserId, String role) {
        String normalized = normalizeTrackingNumber(trackingNumber);
        CurrentTracking current = currentTrackingRepository.findByTrackingNumber(normalized)
                .orElseThrow(() -> new IllegalStateException("No tracking record found for: " + normalized));
        validateCustomerAccess(current, currentUserId, role);

        return trackingEventRepository
                .findByTrackingNumberOrderByEventTimeAsc(normalized)
                .stream()
                .map(this::mapEventToResponse)
                .collect(Collectors.toList());
    }

    // Get latest single event
    public TrackingEventResponse getLatestEvent(String trackingNumber) {
        return getLatestEvent(trackingNumber, null, null);
    }

    public TrackingEventResponse getLatestEvent(String trackingNumber, Long currentUserId, String role) {
        String normalized = normalizeTrackingNumber(trackingNumber);
        CurrentTracking current = currentTrackingRepository.findByTrackingNumber(normalized)
                .orElseThrow(() -> new IllegalStateException("No tracking record found for: " + normalized));
        validateCustomerAccess(current, currentUserId, role);

        TrackingEvent event = trackingEventRepository
                .findFirstByTrackingNumberOrderByEventTimeDesc(normalized)
                .orElseThrow(() -> new IllegalStateException("No tracking events found for: " + normalized));
        return mapEventToResponse(event);
    }

    private void validateCustomerAccess(CurrentTracking current, Long currentUserId, String role) {
        if ("CUSTOMER".equalsIgnoreCase(role) && currentUserId != null && current.getCustomerId() != null) {
            if (!current.getCustomerId().equals(currentUserId)) {
                throw new AccessDeniedException("Unauthorized: Customers may only view tracking for their own shipments.");
            }
        }
    }

    private String normalizeTrackingNumber(String trackingNumber) {
        if (trackingNumber == null || trackingNumber.isBlank()) {
            throw new IllegalArgumentException("Tracking number is required.");
        }
        return trackingNumber.trim().toUpperCase();
    }

    // Realistic Demonstration GPS Route Simulation:
    // Vijayawada -> Guntur -> Ongole -> Markapur -> Customer Destination
    public CompletableFuture<Void> simulateRouteAsync(String trackingNumber) {
        return CompletableFuture.runAsync(() -> {
            log.info("Starting GPS route simulation for trackingNumber: {}", trackingNumber);

            class RouteWaypoint {
                final String location;
                final double lat;
                final double lon;
                final String checkpoint;
                final String status;
                final String desc;

                RouteWaypoint(String location, double lat, double lon, String checkpoint, String status, String desc) {
                    this.location = location;
                    this.lat = lat;
                    this.lon = lon;
                    this.checkpoint = checkpoint;
                    this.status = status;
                    this.desc = desc;
                }
            }

            List<RouteWaypoint> waypoints = List.of(
                new RouteWaypoint("Vijayawada Hub", 16.5062, 80.6480, "Vijayawada Central Logistics Hub", "PICKED_UP", "Shipment collected by transit team"),
                new RouteWaypoint("Guntur Transit", 16.3067, 80.4365, "Guntur Highway Toll Checkpoint", "IN_TRANSIT", "Vehicle in transit along NH16"),
                new RouteWaypoint("Ongole Regional Hub", 15.5057, 80.0499, "Ongole Distribution Center", "ARRIVED_AT_HUB", "Package arrived at regional sorting center"),
                new RouteWaypoint("Markapur Hub", 15.7350, 79.2710, "Markapur Dispatch Station", "OUT_FOR_DELIVERY", "Out with delivery courier for last-mile delivery"),
                new RouteWaypoint("Customer Destination", 15.7400, 79.2800, "Customer Residence", "DELIVERED", "Package successfully delivered and signed by receiver")
            );

            for (RouteWaypoint wp : waypoints) {
                try {
                    Thread.sleep(simulationStepDelayMs);
                    LocationUpdateRequest req = new LocationUpdateRequest(
                            wp.location, wp.lat, wp.lon, wp.checkpoint, wp.status, wp.desc);
                    updateLocation(trackingNumber, req);
                    log.info("Simulation step completed: {} -> {}", trackingNumber, wp.location);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.error("Simulation interrupted for tracking: {}", trackingNumber);
                    break;
                } catch (Exception e) {
                    log.error("Simulation step error for tracking {}: {}", trackingNumber, e.getMessage());
                }
            }
            log.info("GPS route simulation finished for trackingNumber: {}", trackingNumber);
        });
    }

    private void validateCoordinates(Double lat, Double lon) {
        if (lat == null || lat < -90.0 || lat > 90.0) {
            throw new IllegalArgumentException("Invalid latitude: " + lat + ". Must be between -90.0 and +90.0");
        }
        if (lon == null || lon < -180.0 || lon > 180.0) {
            throw new IllegalArgumentException("Invalid longitude: " + lon + ". Must be between -180.0 and +180.0");
        }
    }

    private TrackingEventResponse mapEventToResponse(TrackingEvent e) {
        TrackingEventResponse dto = new TrackingEventResponse();
        dto.setId(e.getId());
        dto.setTrackingNumber(e.getTrackingNumber());
        dto.setShipmentId(e.getShipmentId());
        dto.setCurrentLocation(e.getCurrentLocation());
        dto.setLatitude(e.getLatitude());
        dto.setLongitude(e.getLongitude());
        dto.setCheckpoint(e.getCheckpoint());
        dto.setShipmentStatus(e.getShipmentStatus());
        dto.setDescription(e.getDescription());
        dto.setEventTime(e.getEventTime());
        dto.setEstimatedArrival(e.getEstimatedArrival());
        return dto;
    }

    // Backward compatibility helper
    public TrackingEvent addTrackingEvent(TrackingEvent trackingEvent) {
        LocationUpdateRequest req = new LocationUpdateRequest(
                trackingEvent.getLocation() != null ? trackingEvent.getLocation() : "Unknown",
                16.5062,
                80.6480,
                "Checkpoint",
                trackingEvent.getStatus(),
                trackingEvent.getDescription()
        );
        updateLocation(trackingEvent.getTrackingNumber(), req);
        return trackingEventRepository.findFirstByTrackingNumberOrderByEventTimeDesc(trackingEvent.getTrackingNumber()).orElse(trackingEvent);
    }
}
