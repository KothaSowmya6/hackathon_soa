package com.swiftdispatch.shipment.event;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class ShipmentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ShipmentEventPublisher.class);

    private final WebClient.Builder webClientBuilder;
    private final WebClient directWebClient;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    public ShipmentEventPublisher(WebClient.Builder webClientBuilder) {
        this.webClientBuilder = webClientBuilder;
        this.directWebClient = WebClient.create();
    }

    public void publishShipmentCreated(ShipmentCreatedEvent event) {
        if (event == null || event.getTrackingNumber() == null) {
            return;
        }
        // 1. Initialize tracking directly via Tracking Service REST API
        initializeTracking(event);

        // 2. Notify customer directly via Notification Service REST API
        notifyShipmentStatus(
                event.getCustomerId(),
                event.getTrackingNumber(),
                "SHIPMENT_CREATED",
                event.getSenderAddress()
        );
    }

    public void syncTrackingStatus(String trackingNumber, String status, String description) {
        if (trackingNumber == null || status == null) return;
        Map<String, String> payload = new HashMap<>();
        payload.put("status", status);
        if (description != null) {
            payload.put("description", description);
        }
        try {
            webClientBuilder.build()
                    .post()
                    .uri("http://TRACKING-SERVICE/tracking/internal/{trackingNumber}/status", trackingNumber)
                    .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                    .bodyValue(payload)
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(3))
                    .block();
        } catch (Exception lbEx) {
            try {
                directWebClient.post()
                        .uri("http://localhost:8083/tracking/internal/{trackingNumber}/status", trackingNumber)
                        .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                        .bodyValue(payload)
                        .retrieve()
                        .toBodilessEntity()
                        .timeout(Duration.ofSeconds(3))
                        .block();
            } catch (Exception directEx) {
                log.warn("Tracking service unavailable while syncing status for {} ({}); shipment update preserved.",
                        trackingNumber, directEx.getMessage());
            }
        }
    }

    public void notifyShipmentStatus(Long customerId, String trackingNumber, String status, String location) {
        if (customerId == null || customerId <= 0 || trackingNumber == null || status == null) {
            return;
        }
        String notificationType = mapToNotificationType(status);
        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customerId);
        payload.put("trackingNumber", trackingNumber);
        payload.put("notificationType", notificationType);
        payload.put("currentLocation", (location != null && !location.isBlank()) ? location : "SwiftDispatch Hub");

        try {
            webClientBuilder.build()
                    .post()
                    .uri("http://NOTIFICATION-SERVICE/notifications/internal")
                    .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                    .bodyValue(payload)
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(3))
                    .block();
            log.info("Notified NOTIFICATION-SERVICE via Eureka for tracking={}, type={}",
                    trackingNumber, notificationType);
        } catch (Exception lbEx) {
            try {
                directWebClient.post()
                        .uri("http://localhost:8084/notifications/internal")
                        .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                        .bodyValue(payload)
                        .retrieve()
                        .toBodilessEntity()
                        .timeout(Duration.ofSeconds(3))
                        .block();
                log.info("Notified notification-service via localhost:8084 for tracking={}, type={}",
                        trackingNumber, notificationType);
            } catch (Exception directEx) {
                log.warn("Notification service unavailable for tracking={} ({}); shipment operation succeeded.",
                        trackingNumber, directEx.getMessage());
            }
        }
    }

    private void initializeTracking(ShipmentCreatedEvent event) {
        try {
            webClientBuilder.build()
                    .post()
                    .uri("http://TRACKING-SERVICE/tracking/internal/init")
                    .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                    .bodyValue(event)
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(3))
                    .block();
            log.info("Initialized tracking via Eureka for {}", event.getTrackingNumber());
        } catch (Exception lbEx) {
            try {
                directWebClient.post()
                        .uri("http://localhost:8083/tracking/internal/init")
                        .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                        .bodyValue(event)
                        .retrieve()
                        .toBodilessEntity()
                        .timeout(Duration.ofSeconds(3))
                        .block();
                log.info("Initialized tracking via localhost:8083 for {}", event.getTrackingNumber());
            } catch (Exception directEx) {
                log.warn("Tracking service unavailable during shipment creation for {} ({}); shipment saved.",
                        event.getTrackingNumber(), directEx.getMessage());
            }
        }
    }

    private String mapToNotificationType(String status) {
        return switch (status.trim().toUpperCase()) {
            case "BOOKED", "CREATED", "SHIPMENT_CREATED" -> "SHIPMENT_CREATED";
            case "PICKED_UP", "SHIPMENT_PICKED_UP" -> "SHIPMENT_PICKED_UP";
            case "CANCELLED", "SHIPMENT_CANCELLED" -> "SHIPMENT_CANCELLED";
            default -> status.trim().toUpperCase();
        };
    }
}
