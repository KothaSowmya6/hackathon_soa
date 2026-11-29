package com.swiftdispatch.tracking.event;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class TrackingEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TrackingEventPublisher.class);

    private final WebClient.Builder webClientBuilder;
    private final WebClient directWebClient;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    public TrackingEventPublisher(WebClient.Builder webClientBuilder) {
        this.webClientBuilder = webClientBuilder;
        this.directWebClient = WebClient.create();
    }

    public void publishTrackingUpdated(TrackingUpdatedEvent event) {
        if (event == null || event.getTrackingNumber() == null) {
            return;
        }
        Long customerId = (event.getCustomerId() != null && event.getCustomerId() > 0)
                ? event.getCustomerId()
                : 1L;
        String notificationType = mapToNotificationType(event.getShipmentStatus());

        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customerId);
        payload.put("trackingNumber", event.getTrackingNumber());
        payload.put("notificationType", notificationType);
        payload.put("currentLocation", event.getCurrentLocation() != null ? event.getCurrentLocation() : "In Transit");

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
                    event.getTrackingNumber(), notificationType);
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
                        event.getTrackingNumber(), notificationType);
            } catch (Exception directEx) {
                log.warn("Notification service unavailable for tracking={} ({}); tracking update preserved.",
                        event.getTrackingNumber(), directEx.getMessage());
            }
        }
    }

    public void syncShipmentStatus(String trackingNumber, String status) {
        if (trackingNumber == null || status == null) return;
        Map<String, String> payload = Map.of("status", status);
        try {
            webClientBuilder.build()
                    .put()
                    .uri("http://SHIPMENT-SERVICE/shipments/internal/tracking/{trackingNumber}/status", trackingNumber)
                    .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                    .bodyValue(payload)
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(3))
                    .block();
        } catch (Exception ex) {
            try {
                directWebClient.put()
                        .uri("http://localhost:8082/shipments/internal/tracking/{trackingNumber}/status", trackingNumber)
                        .header("X-Internal-Secret", internalServiceSecret != null ? internalServiceSecret : "")
                        .bodyValue(payload)
                        .retrieve()
                        .toBodilessEntity()
                        .timeout(Duration.ofSeconds(3))
                        .block();
            } catch (Exception directEx) {
                log.debug("Could not sync status to shipment-service for {}: {}", trackingNumber, directEx.getMessage());
            }
        }
    }

    private String mapToNotificationType(String status) {
        if (status == null) return "IN_TRANSIT";
        return switch (status.trim().toUpperCase()) {
            case "BOOKED", "CREATED" -> "SHIPMENT_CREATED";
            case "PICKED_UP" -> "SHIPMENT_PICKED_UP";
            case "CANCELLED" -> "SHIPMENT_CANCELLED";
            default -> status.trim().toUpperCase();
        };
    }
}
