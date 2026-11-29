package com.swiftdispatch.shipment.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.swiftdispatch.shipment.dto.ShipmentRequest;
import com.swiftdispatch.shipment.dto.ShipmentResponse;
import com.swiftdispatch.shipment.dto.UpdateStatusRequest;
import com.swiftdispatch.shipment.entity.Shipment;
import com.swiftdispatch.shipment.entity.ShipmentStatus;
import com.swiftdispatch.shipment.event.ShipmentCreatedEvent;
import com.swiftdispatch.shipment.event.ShipmentEventPublisher;
import com.swiftdispatch.shipment.repository.ShipmentRepository;

@Service
public class ShipmentService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentService.class);
    private static final String ALPHANUMERIC = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ShipmentRepository shipmentRepository;
    private final ShipmentEventPublisher eventPublisher;

    public ShipmentService(ShipmentRepository shipmentRepository,
                           ShipmentEventPublisher eventPublisher) {
        this.shipmentRepository = shipmentRepository;
        this.eventPublisher = eventPublisher;
    }

    private String generateTrackingNumber() {
        String trackingNumber;
        do {
            StringBuilder sb = new StringBuilder("SD");
            for (int i = 0; i < 8; i++) {
                sb.append(ALPHANUMERIC.charAt(RANDOM.nextInt(ALPHANUMERIC.length())));
            }
            trackingNumber = sb.toString();
        } while (shipmentRepository.existsByTrackingNumber(trackingNumber));
        return trackingNumber;
    }

    @Transactional
    public ShipmentResponse createShipment(ShipmentRequest request, Long authenticatedUserId) {
        Shipment shipment = new Shipment();

        Long targetCustomerId = (authenticatedUserId != null) ? authenticatedUserId : request.getCustomerId();
        if (targetCustomerId == null) {
            targetCustomerId = 1L; // Fallback customer ID if not authenticated
        }

        shipment.setCustomerId(targetCustomerId);
        shipment.setTrackingNumber(generateTrackingNumber());
        shipment.setSenderName(request.getSenderName());
        shipment.setSenderAddress(request.getSenderAddress());
        shipment.setSenderPhone(request.getSenderPhone());
        shipment.setReceiverName(request.getReceiverName());
        shipment.setReceiverAddress(request.getReceiverAddress());
        shipment.setReceiverPhone(request.getReceiverPhone());
        shipment.setPackageDescription(request.getPackageDescription());
        shipment.setPackageWeight(request.getPackageWeight());
        shipment.setShipmentDate(LocalDateTime.now());
        shipment.setExpectedDeliveryDate(request.getExpectedDeliveryDate() != null
                ? request.getExpectedDeliveryDate()
                : LocalDateTime.now().plusDays(3));
        shipment.setShipmentStatus(ShipmentStatus.BOOKED);

        Shipment saved = shipmentRepository.save(shipment);
        log.info("Shipment created successfully with id {} and trackingNumber {}", saved.getId(), saved.getTrackingNumber());

        // Publish event to RabbitMQ
        ShipmentCreatedEvent event = new ShipmentCreatedEvent(
                saved.getId(),
                saved.getTrackingNumber(),
                saved.getCustomerId(),
                saved.getSenderName(),
                saved.getSenderAddress(),
                saved.getReceiverName(),
                saved.getReceiverAddress(),
                saved.getPackageDescription(),
                saved.getShipmentStatus().name(),
                saved.getCreatedAt(),
                saved.getExpectedDeliveryDate()
        );
        eventPublisher.publishShipmentCreated(event);

        return mapToResponse(saved);
    }

    public List<ShipmentResponse> getAllShipments() {
        return shipmentRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public ShipmentResponse getShipmentById(Long id, Long currentUserId, String role) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Shipment not found with id: " + id));

        validateOwnership(shipment, currentUserId, role);
        return mapToResponse(shipment);
    }

    public ShipmentResponse getShipmentByTrackingNumber(String trackingNumber) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber.trim().toUpperCase())
                .orElseThrow(() -> new IllegalStateException("Shipment not found with tracking number: " + trackingNumber));
        return mapToResponse(shipment);
    }

    public List<ShipmentResponse> getShipmentsByCustomerId(Long customerId, Long currentUserId, String role) {
        if ("CUSTOMER".equalsIgnoreCase(role) && currentUserId != null && !currentUserId.equals(customerId)) {
            throw new AccessDeniedException("Unauthorized: Customers may only view their own shipments");
        }
        return shipmentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ShipmentResponse updateShipment(Long id, ShipmentRequest request, Long currentUserId, String role) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Shipment not found with id: " + id));

        validateOwnership(shipment, currentUserId, role);

        if (request.getSenderName() != null) shipment.setSenderName(request.getSenderName());
        if (request.getSenderAddress() != null) shipment.setSenderAddress(request.getSenderAddress());
        if (request.getSenderPhone() != null) shipment.setSenderPhone(request.getSenderPhone());
        if (request.getReceiverName() != null) shipment.setReceiverName(request.getReceiverName());
        if (request.getReceiverAddress() != null) shipment.setReceiverAddress(request.getReceiverAddress());
        if (request.getReceiverPhone() != null) shipment.setReceiverPhone(request.getReceiverPhone());
        if (request.getPackageDescription() != null) shipment.setPackageDescription(request.getPackageDescription());
        if (request.getPackageWeight() != null) shipment.setPackageWeight(request.getPackageWeight());
        if (request.getExpectedDeliveryDate() != null) shipment.setExpectedDeliveryDate(request.getExpectedDeliveryDate());

        Shipment updated = shipmentRepository.save(shipment);
        return mapToResponse(updated);
    }

    @Transactional
    public ShipmentResponse updateStatus(Long id, UpdateStatusRequest request) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Shipment not found with id: " + id));

        shipment.setShipmentStatus(request.getStatus());
        Shipment updated = shipmentRepository.save(shipment);
        eventPublisher.syncTrackingStatus(
                updated.getTrackingNumber(),
                updated.getShipmentStatus().name(),
                request.getDescription()
        );
        String location = (request.getLocation() != null && !request.getLocation().isBlank())
                ? request.getLocation()
                : updated.getSenderAddress();
        eventPublisher.notifyShipmentStatus(
                updated.getCustomerId(),
                updated.getTrackingNumber(),
                updated.getShipmentStatus().name(),
                location
        );
        return mapToResponse(updated);
    }

    @Transactional
    public void updateStatusByTrackingNumber(String trackingNumber, ShipmentStatus status) {
        shipmentRepository.findByTrackingNumber(trackingNumber.trim().toUpperCase())
                .ifPresent(shipment -> {
                    shipment.setShipmentStatus(status);
                    shipmentRepository.save(shipment);
                });
    }

    @Transactional
    public ShipmentResponse cancelShipment(Long id, Long currentUserId, String role) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Shipment not found with id: " + id));

        validateOwnership(shipment, currentUserId, role);

        if (shipment.getShipmentStatus() == ShipmentStatus.DELIVERED) {
            throw new IllegalArgumentException("Delivered shipments cannot be cancelled.");
        }
        if ("CUSTOMER".equalsIgnoreCase(role) && shipment.getShipmentStatus() != ShipmentStatus.BOOKED) {
            throw new IllegalArgumentException("Customers can only cancel shipments that are still in BOOKED status.");
        }
        if (shipment.getShipmentStatus() == ShipmentStatus.CANCELLED) {
            return mapToResponse(shipment);
        }

        shipment.setShipmentStatus(ShipmentStatus.CANCELLED);
        Shipment saved = shipmentRepository.save(shipment);
        eventPublisher.syncTrackingStatus(saved.getTrackingNumber(), "CANCELLED", "Shipment cancelled by user.");
        eventPublisher.notifyShipmentStatus(
                saved.getCustomerId(),
                saved.getTrackingNumber(),
                "SHIPMENT_CANCELLED",
                saved.getSenderAddress()
        );
        return mapToResponse(saved);
    }

    @Transactional
    public void deleteShipment(Long id, Long currentUserId, String role) {
        cancelShipment(id, currentUserId, role);
    }

    private void validateOwnership(Shipment shipment, Long currentUserId, String role) {
        if (role == null) return;
        if ("ADMIN".equalsIgnoreCase(role) || "DELIVERY_AGENT".equalsIgnoreCase(role)) {
            return;
        }
        if ("CUSTOMER".equalsIgnoreCase(role) && currentUserId != null) {
            if (!shipment.getCustomerId().equals(currentUserId)) {
                throw new AccessDeniedException("Unauthorized: Customers may only view their own shipments");
            }
        }
    }

    public ShipmentResponse mapToResponse(Shipment s) {
        ShipmentResponse dto = new ShipmentResponse();
        dto.setId(s.getId());
        dto.setTrackingNumber(s.getTrackingNumber());
        dto.setCustomerId(s.getCustomerId());
        dto.setSenderName(s.getSenderName());
        dto.setSenderAddress(s.getSenderAddress());
        dto.setSenderPhone(s.getSenderPhone());
        dto.setReceiverName(s.getReceiverName());
        dto.setReceiverAddress(s.getReceiverAddress());
        dto.setReceiverPhone(s.getReceiverPhone());
        dto.setPackageDescription(s.getPackageDescription());
        dto.setPackageWeight(s.getPackageWeight());
        dto.setShipmentDate(s.getShipmentDate());
        dto.setExpectedDeliveryDate(s.getExpectedDeliveryDate());
        dto.setShipmentStatus(s.getShipmentStatus());
        dto.setCreatedAt(s.getCreatedAt());
        dto.setUpdatedAt(s.getUpdatedAt());
        return dto;
    }
}
