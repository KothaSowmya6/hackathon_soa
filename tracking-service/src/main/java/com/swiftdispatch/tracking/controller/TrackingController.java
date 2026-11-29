package com.swiftdispatch.tracking.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.swiftdispatch.tracking.dto.*;
import com.swiftdispatch.tracking.entity.TrackingEvent;
import com.swiftdispatch.tracking.event.ShipmentCreatedEvent;
import com.swiftdispatch.tracking.security.UserPrincipal;
import com.swiftdispatch.tracking.service.TrackingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/tracking")
public class TrackingController {

    private final TrackingService trackingService;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    // Update location (Agent / Admin)
    @PostMapping("/{trackingNumber}/location")
    @PreAuthorize("hasAnyRole('DELIVERY_AGENT', 'ADMIN')")
    public ResponseEntity<TrackingResponse> updateLocation(
            @PathVariable String trackingNumber,
            @Valid @RequestBody LocationUpdateRequest request) {

        return ResponseEntity.ok(trackingService.updateLocation(trackingNumber, request));
    }

    // Update status (Agent / Admin)
    @PutMapping("/{trackingNumber}/status")
    @PreAuthorize("hasAnyRole('DELIVERY_AGENT', 'ADMIN')")
    public ResponseEntity<TrackingResponse> updateStatus(
            @PathVariable String trackingNumber,
            @Valid @RequestBody StatusUpdateRequest request) {

        return ResponseEntity.ok(trackingService.updateStatus(trackingNumber, request));
    }

    // Get latest tracking + history (Public lookup / Customer-isolated when authenticated as CUSTOMER)
    @GetMapping("/{trackingNumber}")
    public ResponseEntity<TrackingResponse> getTracking(
            @PathVariable String trackingNumber,
            Authentication authentication) {

        return ResponseEntity.ok(trackingService.getTrackingDetails(
                trackingNumber, extractUserId(authentication), extractUserRole(authentication)));
    }

    // Get latest single event
    @GetMapping("/{trackingNumber}/latest")
    public ResponseEntity<TrackingEventResponse> getLatestEvent(
            @PathVariable String trackingNumber,
            Authentication authentication) {

        return ResponseEntity.ok(trackingService.getLatestEvent(
                trackingNumber, extractUserId(authentication), extractUserRole(authentication)));
    }

    // Get full tracking history
    @GetMapping("/{trackingNumber}/history")
    public ResponseEntity<List<TrackingEventResponse>> getTrackingHistory(
            @PathVariable String trackingNumber,
            Authentication authentication) {

        return ResponseEntity.ok(trackingService.getTrackingHistory(
                trackingNumber, extractUserId(authentication), extractUserRole(authentication)));
    }

    // Start demonstration GPS simulation route
    @PostMapping("/{trackingNumber}/simulate")
    public ResponseEntity<Map<String, String>> simulateRoute(
            @PathVariable String trackingNumber) {

        trackingService.simulateRouteAsync(trackingNumber);
        return ResponseEntity.ok(Map.of(
                "message", "Simulation started for " + trackingNumber,
                "route", "Vijayawada -> Guntur -> Ongole -> Markapur -> Customer Destination"
        ));
    }

    // Backward compatibility endpoint for legacy POST /tracking (Agent / Admin only)
    @PostMapping
    @PreAuthorize("hasAnyRole('DELIVERY_AGENT', 'ADMIN')")
    public ResponseEntity<TrackingEvent> addTrackingEvent(
            @RequestBody TrackingEvent trackingEvent) {

        return ResponseEntity.ok(trackingService.addTrackingEvent(trackingEvent));
    }

    // Internal service-to-service tracking initialization (blocked at API Gateway)
    @PostMapping("/internal/init")
    public ResponseEntity<Void> initializeInternalTracking(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody ShipmentCreatedEvent event) {
        validateInternalSecret(secret);
        trackingService.initializeTracking(event);
        return ResponseEntity.ok().build();
    }

    // Internal status sync from shipment-service when Admin/Customer changes shipment status
    @PostMapping("/internal/{trackingNumber}/status")
    public ResponseEntity<TrackingResponse> syncInternalStatus(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @PathVariable String trackingNumber,
            @RequestBody StatusUpdateRequest request) {
        validateInternalSecret(secret);
        return ResponseEntity.ok(trackingService.updateStatus(trackingNumber, request));
    }

    private void validateInternalSecret(String secret) {
        if (internalServiceSecret != null && !internalServiceSecret.isBlank()
                && !internalServiceSecret.equals(secret)) {
            throw new AccessDeniedException("Forbidden: Invalid internal service credentials.");
        }
    }

    private Long extractUserId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getUserId();
        }
        return null;
    }

    private String extractUserRole(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getRole();
        }
        return null;
    }
}
