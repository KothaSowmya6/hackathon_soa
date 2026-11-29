package com.swiftdispatch.notification.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.swiftdispatch.notification.dto.NotificationRequest;
import com.swiftdispatch.notification.entity.Notification;
import com.swiftdispatch.notification.event.TrackingUpdatedEvent;
import com.swiftdispatch.notification.repository.NotificationRepository;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private static final Set<String> SINGLE_ALERT_TYPES = Set.of(
            "SHIPMENT_CREATED", "BOOKED",
            "SHIPMENT_PICKED_UP", "PICKED_UP",
            "OUT_FOR_DELIVERY", "DELIVERED",
            "SHIPMENT_CANCELLED", "CANCELLED"
    );

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    public NotificationService(NotificationRepository notificationRepository,
                               EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
    }

    @Transactional
    public Notification createFromRequest(NotificationRequest request) {
        if (request == null || request.getCustomerId() == null || request.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Valid positive customerId is required.");
        }
        if (request.getTrackingNumber() == null || request.getTrackingNumber().isBlank()) {
            throw new IllegalArgumentException("Tracking number is required.");
        }
        if (request.getNotificationType() == null || request.getNotificationType().isBlank()) {
            throw new IllegalArgumentException("Notification type is required.");
        }

        String trackingNumber = request.getTrackingNumber().trim().toUpperCase();
        String notificationType = request.getNotificationType().trim().toUpperCase();
        String location = (request.getCurrentLocation() != null && !request.getCurrentLocation().isBlank())
                ? request.getCurrentLocation().trim()
                : "Distribution Network";

        String message = (request.getMessage() != null && !request.getMessage().isBlank())
                ? request.getMessage().trim()
                : generateNotificationMessage(trackingNumber, notificationType, location);

        if (isDuplicate(trackingNumber, notificationType, message)) {
            log.info("Duplicate notification ignored for trackingNumber={}, type={}", trackingNumber, notificationType);
            return null;
        }

        Notification notification = new Notification();
        notification.setCustomerId(request.getCustomerId());
        notification.setTrackingNumber(trackingNumber);
        notification.setMessage(message);
        notification.setNotificationType(notificationType);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setRead(false);

        String recipientEmail = (request.getCustomerEmail() != null && !request.getCustomerEmail().isBlank())
                ? request.getCustomerEmail().trim()
                : "customer" + request.getCustomerId() + "@swiftdispatch.com";

        boolean emailSent = emailService.sendEmail(
                recipientEmail,
                "SwiftDispatch Update: Shipment " + trackingNumber,
                message
        );

        if (emailSent) {
            notification.setDeliveryStatus("SENT");
            notification.setSentAt(LocalDateTime.now());
        } else {
            notification.setDeliveryStatus("SKIPPED");
        }

        Notification saved = notificationRepository.save(notification);
        log.info("Notification saved: id={}, tracking={}, type={}, deliveryStatus={}",
                saved.getId(), saved.getTrackingNumber(), saved.getNotificationType(), saved.getDeliveryStatus());
        return saved;
    }

    @Transactional
    public Notification processTrackingUpdated(TrackingUpdatedEvent event) {
        if (event == null || event.getTrackingNumber() == null || event.getTrackingNumber().isBlank()) {
            throw new IllegalArgumentException("Tracking number is required in tracking event.");
        }
        Long customerId = (event.getCustomerId() != null && event.getCustomerId() > 0)
                ? event.getCustomerId()
                : 1L;
        String status = event.getShipmentStatus() != null && !event.getShipmentStatus().isBlank()
                ? event.getShipmentStatus().trim().toUpperCase()
                : "IN_TRANSIT";

        NotificationRequest req = new NotificationRequest(
                customerId,
                event.getTrackingNumber(),
                status,
                null,
                event.getCurrentLocation()
        );
        return createFromRequest(req);
    }

    private boolean isDuplicate(String trackingNumber, String notificationType, String message) {
        if (SINGLE_ALERT_TYPES.contains(notificationType)) {
            return notificationRepository.existsByTrackingNumberAndNotificationType(trackingNumber, notificationType);
        }
        return notificationRepository.existsByTrackingNumberAndNotificationTypeAndMessage(
                trackingNumber, notificationType, message);
    }

    private String generateNotificationMessage(String trackingNumber, String status, String loc) {
        return switch (status) {
            case "SHIPMENT_CREATED", "BOOKED" ->
                    "Your shipment " + trackingNumber + " has been booked successfully at " + loc + ".";
            case "SHIPMENT_PICKED_UP", "PICKED_UP" ->
                    "Your package " + trackingNumber + " has been picked up from " + loc + ".";
            case "IN_TRANSIT" ->
                    "Your shipment " + trackingNumber + " is currently in transit near " + loc + ".";
            case "ARRIVED_AT_HUB" ->
                    "Your package " + trackingNumber + " has arrived at hub: " + loc + ".";
            case "OUT_FOR_DELIVERY" ->
                    "Great news! Your package " + trackingNumber + " is out for delivery from " + loc + ".";
            case "DELIVERED" ->
                    "Your package " + trackingNumber + " has been successfully delivered at " + loc + ". Thank you for choosing SwiftDispatch!";
            case "FAILED_DELIVERY" ->
                    "Delivery attempt failed for " + trackingNumber + " at " + loc + ". We will attempt redelivery soon.";
            case "SHIPMENT_CANCELLED", "CANCELLED" ->
                    "Your shipment " + trackingNumber + " has been cancelled.";
            default ->
                    "Update for shipment " + trackingNumber + ": Status is " + status + " at " + loc + ".";
        };
    }

    public List<Notification> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Notification> getNotificationsByCustomerId(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Valid customerId is required.");
        }
        return notificationRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public List<Notification> getNotificationsByTrackingNumber(String trackingNumber) {
        if (trackingNumber == null || trackingNumber.isBlank()) {
            throw new IllegalArgumentException("Tracking number is required.");
        }
        return notificationRepository.findByTrackingNumberOrderByCreatedAtDesc(trackingNumber.trim().toUpperCase());
    }

    @Transactional
    public Notification markAsRead(Long id) {
        return markAsRead(id, null, null);
    }

    @Transactional
    public Notification markAsRead(Long id, Long currentUserId, String role) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Notification not found with id: " + id));
        if ("CUSTOMER".equalsIgnoreCase(role) && currentUserId != null
                && !currentUserId.equals(notification.getCustomerId())) {
            throw new AccessDeniedException("Unauthorized: Customers may only update their own notifications.");
        }
        notification.setRead(true);
        return notificationRepository.save(notification);
    }

    @Transactional
    public List<Notification> markAllAsReadForCustomer(Long customerId) {
        List<Notification> list = notificationRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        list.forEach(n -> n.setRead(true));
        return notificationRepository.saveAll(list);
    }

    @Transactional
    public Notification createNotification(Notification notification) {
        if (notification.getCustomerId() == null || notification.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Valid positive customerId is required.");
        }
        if (notification.getTrackingNumber() == null || notification.getTrackingNumber().isBlank()) {
            throw new IllegalArgumentException("Tracking number is required.");
        }
        if (notification.getMessage() == null || notification.getMessage().isBlank()) {
            throw new IllegalArgumentException("Notification message is required.");
        }
        if (notification.getCreatedAt() == null) {
            notification.setCreatedAt(LocalDateTime.now());
        }
        if (notification.getDeliveryStatus() == null || notification.getDeliveryStatus().isBlank()) {
            notification.setDeliveryStatus("SKIPPED");
        }
        if (notification.getNotificationType() == null || notification.getNotificationType().isBlank()) {
            notification.setNotificationType("GENERAL_UPDATE");
        }
        return notificationRepository.save(notification);
    }
}
