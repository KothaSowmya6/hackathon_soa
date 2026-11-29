package com.swiftdispatch.notification.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.swiftdispatch.notification.dto.NotificationRequest;
import com.swiftdispatch.notification.entity.Notification;
import com.swiftdispatch.notification.event.TrackingUpdatedEvent;
import com.swiftdispatch.notification.security.UserPrincipal;
import com.swiftdispatch.notification.service.NotificationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Get all notifications (Admin)
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Notification>> getAllNotifications() {
        return ResponseEntity.ok(notificationService.getAllNotifications());
    }

    // Get notifications for customer
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Notification>> getCustomerNotifications(
            @PathVariable Long customerId,
            Authentication authentication) {

        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            if ("CUSTOMER".equalsIgnoreCase(principal.getRole()) && !customerId.equals(principal.getUserId())) {
                throw new AccessDeniedException("Unauthorized: Customers may only view their own notifications.");
            }
        }
        return ResponseEntity.ok(notificationService.getNotificationsByCustomerId(customerId));
    }

    // Get notifications by tracking number (canonical)
    @GetMapping("/tracking/{trackingNumber}")
    public ResponseEntity<List<Notification>> getNotificationsByTracking(
            @PathVariable String trackingNumber) {

        return ResponseEntity.ok(notificationService.getNotificationsByTrackingNumber(trackingNumber));
    }

    // Mark notification as read (owner customer, delivery agent, or admin)
    @PutMapping("/{id}/read")
    public ResponseEntity<Notification> markAsRead(
            @PathVariable Long id,
            Authentication authentication) {

        Long userId = null;
        String role = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            userId = principal.getUserId();
            role = principal.getRole();
        }
        return ResponseEntity.ok(notificationService.markAsRead(id, userId, role));
    }

    // Mark all notifications for a customer as read
    @PutMapping("/customer/{customerId}/read-all")
    public ResponseEntity<List<Notification>> markAllAsRead(
            @PathVariable Long customerId,
            Authentication authentication) {

        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            if ("CUSTOMER".equalsIgnoreCase(principal.getRole()) && !customerId.equals(principal.getUserId())) {
                throw new AccessDeniedException("Unauthorized: Customers may only update their own notifications.");
            }
        }
        return ResponseEntity.ok(notificationService.markAllAsReadForCustomer(customerId));
    }

    // Manual notification dispatch (Admin or Delivery Agent only)
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DELIVERY_AGENT')")
    public ResponseEntity<Notification> createNotification(
            @Valid @RequestBody NotificationRequest request) {

        Notification created = notificationService.createFromRequest(request);
        if (created == null) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Internal Direct REST notification creation endpoint (called by Shipment/Tracking services, blocked at API Gateway)
    @PostMapping("/internal")
    public ResponseEntity<Notification> createInternalNotification(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @Valid @RequestBody NotificationRequest request) {

        validateInternalSecret(secret);
        Notification created = notificationService.createFromRequest(request);
        if (created == null) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Internal Direct REST event compatibility endpoint
    @PostMapping("/internal/event")
    public ResponseEntity<Notification> receiveInternalTrackingEvent(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody TrackingUpdatedEvent event) {

        validateInternalSecret(secret);
        Notification created = notificationService.processTrackingUpdated(event);
        if (created == null) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Backward compatibility for GET /notifications/{trackingNumber}
    @GetMapping("/{trackingNumber}")
    public ResponseEntity<List<Notification>> getNotificationsLegacy(
            @PathVariable String trackingNumber) {

        return ResponseEntity.ok(notificationService.getNotificationsByTrackingNumber(trackingNumber));
    }

    private void validateInternalSecret(String secret) {
        if (internalServiceSecret != null && !internalServiceSecret.isBlank()
                && !internalServiceSecret.equals(secret)) {
            throw new AccessDeniedException("Forbidden: Invalid internal service credentials.");
        }
    }
}
