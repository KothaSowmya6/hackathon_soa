package com.swiftdispatch.shipment.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.swiftdispatch.shipment.dto.ShipmentRequest;
import com.swiftdispatch.shipment.dto.ShipmentResponse;
import com.swiftdispatch.shipment.dto.UpdateStatusRequest;
import com.swiftdispatch.shipment.entity.ShipmentStatus;
import com.swiftdispatch.shipment.security.UserPrincipal;
import com.swiftdispatch.shipment.service.ShipmentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/shipments")
public class ShipmentController {

    private final ShipmentService shipmentService;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    // Create shipment
    @PostMapping
    public ResponseEntity<ShipmentResponse> createShipment(
            @Valid @RequestBody ShipmentRequest request,
            Authentication authentication) {

        Long currentUserId = extractUserId(authentication);
        ShipmentResponse created = shipmentService.createShipment(request, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Get all shipments (Admin or Delivery Agent)
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DELIVERY_AGENT')")
    public ResponseEntity<List<ShipmentResponse>> getAllShipments() {
        return ResponseEntity.ok(shipmentService.getAllShipments());
    }

    // Get shipment by ID
    @GetMapping("/{id}")
    public ResponseEntity<ShipmentResponse> getShipmentById(
            @PathVariable Long id,
            Authentication authentication) {

        Long currentUserId = extractUserId(authentication);
        String role = extractUserRole(authentication);
        return ResponseEntity.ok(shipmentService.getShipmentById(id, currentUserId, role));
    }

    // Get shipment by tracking number (Public query)
    @GetMapping("/tracking/{trackingNumber}")
    public ResponseEntity<ShipmentResponse> getShipmentByTrackingNumber(
            @PathVariable String trackingNumber) {

        return ResponseEntity.ok(shipmentService.getShipmentByTrackingNumber(trackingNumber));
    }

    // Get shipments by customer ID
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<ShipmentResponse>> getShipmentsByCustomerId(
            @PathVariable Long customerId,
            Authentication authentication) {

        Long currentUserId = extractUserId(authentication);
        String role = extractUserRole(authentication);
        return ResponseEntity.ok(shipmentService.getShipmentsByCustomerId(customerId, currentUserId, role));
    }

    // Update shipment details
    @PutMapping("/{id}")
    public ResponseEntity<ShipmentResponse> updateShipment(
            @PathVariable Long id,
            @Valid @RequestBody ShipmentRequest request,
            Authentication authentication) {

        Long currentUserId = extractUserId(authentication);
        String role = extractUserRole(authentication);
        return ResponseEntity.ok(shipmentService.updateShipment(id, request, currentUserId, role));
    }

    // Update shipment status (Delivery Agent or Admin)
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DELIVERY_AGENT')")
    public ResponseEntity<ShipmentResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request) {

        return ResponseEntity.ok(shipmentService.updateStatus(id, request));
    }

    // Cancel shipment (returns updated CANCELLED shipment)
    @PutMapping("/{id}/cancel")
    public ResponseEntity<ShipmentResponse> cancelShipment(
            @PathVariable Long id,
            Authentication authentication) {

        Long currentUserId = extractUserId(authentication);
        String role = extractUserRole(authentication);
        return ResponseEntity.ok(shipmentService.cancelShipment(id, currentUserId, role));
    }

    // Cancel / delete shipment (soft-cancels to CANCELLED preserving audit trail)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteShipment(
            @PathVariable Long id,
            Authentication authentication) {

        Long currentUserId = extractUserId(authentication);
        String role = extractUserRole(authentication);
        shipmentService.deleteShipment(id, currentUserId, role);
        return ResponseEntity.noContent().build();
    }

    // Internal status sync from tracking-service (blocked at API Gateway)
    @PutMapping("/internal/tracking/{trackingNumber}/status")
    public ResponseEntity<Void> syncStatusFromTracking(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @PathVariable String trackingNumber,
            @RequestBody Map<String, String> body) {

        if (internalServiceSecret != null && !internalServiceSecret.isBlank()
                && !internalServiceSecret.equals(secret)) {
            throw new AccessDeniedException("Forbidden: Invalid internal service credentials.");
        }

        String statusStr = body.get("status");
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                ShipmentStatus status = ShipmentStatus.valueOf(statusStr.trim().toUpperCase());
                shipmentService.updateStatusByTrackingNumber(trackingNumber, status);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return ResponseEntity.ok().build();
    }

    private Long extractUserId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal) {
            return ((UserPrincipal) authentication.getPrincipal()).getUserId();
        }
        return null;
    }

    private String extractUserRole(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal) {
            return ((UserPrincipal) authentication.getPrincipal()).getRole();
        }
        return null;
    }
}
