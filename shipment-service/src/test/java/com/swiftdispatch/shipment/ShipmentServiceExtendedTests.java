package com.swiftdispatch.shipment;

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

import com.swiftdispatch.shipment.dto.ShipmentRequest;
import com.swiftdispatch.shipment.dto.ShipmentResponse;
import com.swiftdispatch.shipment.entity.Shipment;
import com.swiftdispatch.shipment.entity.ShipmentStatus;
import com.swiftdispatch.shipment.event.ShipmentCreatedEvent;
import com.swiftdispatch.shipment.event.ShipmentEventPublisher;
import com.swiftdispatch.shipment.repository.ShipmentRepository;
import com.swiftdispatch.shipment.service.ShipmentService;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceExtendedTests {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private ShipmentEventPublisher eventPublisher;

    @InjectMocks
    private ShipmentService shipmentService;

    private Shipment bookedShipment;

    @BeforeEach
    void setUp() {
        bookedShipment = new Shipment();
        bookedShipment.setId(50L);
        bookedShipment.setTrackingNumber("SDEXT12345");
        bookedShipment.setCustomerId(10L);
        bookedShipment.setSenderName("Sender");
        bookedShipment.setSenderAddress("Vijayawada");
        bookedShipment.setSenderPhone("+919000000001");
        bookedShipment.setReceiverName("Receiver");
        bookedShipment.setReceiverAddress("Markapur");
        bookedShipment.setReceiverPhone("+919000000002");
        bookedShipment.setPackageDescription("Docs");
        bookedShipment.setPackageWeight(1.5);
        bookedShipment.setShipmentStatus(ShipmentStatus.BOOKED);
        bookedShipment.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("Get shipment by tracking number normalizes case and throws on missing")
    void getByTrackingNumber_ValidAndMissing() {
        when(shipmentRepository.findByTrackingNumber("SDEXT12345")).thenReturn(Optional.of(bookedShipment));
        when(shipmentRepository.findByTrackingNumber("SDMISSING")).thenReturn(Optional.empty());

        ShipmentResponse res = shipmentService.getShipmentByTrackingNumber("  sdext12345 ");
        assertEquals("SDEXT12345", res.getTrackingNumber());

        assertThrows(IllegalStateException.class, () -> shipmentService.getShipmentByTrackingNumber("SDMISSING"));
    }

    @Test
    @DisplayName("Customer cannot query another customer's shipments list")
    void getShipmentsByCustomerId_IdorRejected() {
        assertThrows(AccessDeniedException.class,
                () -> shipmentService.getShipmentsByCustomerId(10L, 99L, "CUSTOMER"));

        when(shipmentRepository.findByCustomerIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(bookedShipment));
        List<ShipmentResponse> own = shipmentService.getShipmentsByCustomerId(10L, 10L, "CUSTOMER");
        assertEquals(1, own.size());
    }

    @Test
    @DisplayName("Update shipment details checks ownership and persists fields")
    void updateShipment_OwnershipAndUpdate() {
        ShipmentRequest req = new ShipmentRequest();
        req.setReceiverName("Updated Name");
        req.setReceiverAddress("Ongole");
        req.setPackageWeight(4.0);

        when(shipmentRepository.findById(50L)).thenReturn(Optional.of(bookedShipment));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(AccessDeniedException.class,
                () -> shipmentService.updateShipment(50L, req, 99L, "CUSTOMER"));

        ShipmentResponse updated = shipmentService.updateShipment(50L, req, 10L, "CUSTOMER");
        assertEquals("Updated Name", updated.getReceiverName());
        assertEquals("Ongole", updated.getReceiverAddress());
        assertEquals(4.0, updated.getPackageWeight());
    }

    @Test
    @DisplayName("Customer can cancel own BOOKED shipment but not IN_TRANSIT or DELIVERED")
    void cancelShipment_Rules() {
        when(shipmentRepository.findById(50L)).thenReturn(Optional.of(bookedShipment));
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));

        ShipmentResponse cancelled = shipmentService.cancelShipment(50L, 10L, "CUSTOMER");
        assertEquals(ShipmentStatus.CANCELLED, cancelled.getShipmentStatus());
        verify(eventPublisher).syncTrackingStatus(eq("SDEXT12345"), eq("CANCELLED"), anyString());
        verify(eventPublisher).notifyShipmentStatus(eq(10L), eq("SDEXT12345"), eq("SHIPMENT_CANCELLED"), anyString());

        bookedShipment.setShipmentStatus(ShipmentStatus.IN_TRANSIT);
        assertThrows(IllegalArgumentException.class,
                () -> shipmentService.cancelShipment(50L, 10L, "CUSTOMER"));

        // Admin CAN cancel IN_TRANSIT
        ShipmentResponse adminCancelled = shipmentService.cancelShipment(50L, 1L, "ADMIN");
        assertEquals(ShipmentStatus.CANCELLED, adminCancelled.getShipmentStatus());

        // Nobody can cancel DELIVERED
        bookedShipment.setShipmentStatus(ShipmentStatus.DELIVERED);
        assertThrows(IllegalArgumentException.class,
                () -> shipmentService.cancelShipment(50L, 1L, "ADMIN"));
    }

    @Test
    @DisplayName("ShipmentEventPublisher degrades gracefully when downstream services are offline")
    void eventPublisher_GracefulDegradationWhenOffline() {
        ShipmentEventPublisher publisher = new ShipmentEventPublisher(WebClient.builder());
        ShipmentCreatedEvent event = new ShipmentCreatedEvent(
                1L, "SDDOWN1234", 10L, "S", "Vijayawada", "R", "Markapur",
                "Box", "BOOKED", LocalDateTime.now(), LocalDateTime.now().plusDays(3)
        );

        assertDoesNotThrow(() -> publisher.publishShipmentCreated(event));
        assertDoesNotThrow(() -> publisher.syncTrackingStatus("SDDOWN1234", "IN_TRANSIT", "Test"));
        assertDoesNotThrow(() -> publisher.notifyShipmentStatus(10L, "SDDOWN1234", "SHIPMENT_CREATED", "Vijayawada"));
    }
}
