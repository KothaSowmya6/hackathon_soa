package com.swiftdispatch.shipment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.swiftdispatch.shipment.dto.ShipmentRequest;
import com.swiftdispatch.shipment.dto.ShipmentResponse;
import com.swiftdispatch.shipment.dto.UpdateStatusRequest;
import com.swiftdispatch.shipment.entity.Shipment;
import com.swiftdispatch.shipment.entity.ShipmentStatus;
import com.swiftdispatch.shipment.event.ShipmentCreatedEvent;
import com.swiftdispatch.shipment.event.ShipmentEventPublisher;
import com.swiftdispatch.shipment.repository.ShipmentRepository;
import com.swiftdispatch.shipment.service.ShipmentService;

@ExtendWith(MockitoExtension.class)
public class ShipmentServiceTests {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private ShipmentEventPublisher eventPublisher;

    @InjectMocks
    private ShipmentService shipmentService;

    private Shipment sampleShipment;

    @BeforeEach
    void setUp() {
        sampleShipment = new Shipment();
        sampleShipment.setId(101L);
        sampleShipment.setTrackingNumber("SDTEST12345");
        sampleShipment.setCustomerId(1L);
        sampleShipment.setSenderName("Origin Sender");
        sampleShipment.setSenderAddress("Vijayawada Hub");
        sampleShipment.setSenderPhone("+919000000001");
        sampleShipment.setReceiverName("Destination Receiver");
        sampleShipment.setReceiverAddress("Markapur");
        sampleShipment.setReceiverPhone("+919000000002");
        sampleShipment.setPackageDescription("Standard Package");
        sampleShipment.setPackageWeight(3.5);
        sampleShipment.setShipmentStatus(ShipmentStatus.BOOKED);
        sampleShipment.setCreatedAt(LocalDateTime.now());
        sampleShipment.setExpectedDeliveryDate(LocalDateTime.now().plusDays(3));
    }

    @Test
    @DisplayName("Test 1: Successful Shipment Booking & Tracking # Generation")
    void testSuccessfulShipmentBooking() {
        ShipmentRequest request = new ShipmentRequest();
        request.setSenderName("Origin Sender");
        request.setSenderAddress("Vijayawada Hub");
        request.setSenderPhone("+919000000001");
        request.setReceiverName("Destination Receiver");
        request.setReceiverAddress("Markapur");
        request.setReceiverPhone("+919000000002");
        request.setPackageDescription("Standard Package");
        request.setPackageWeight(3.5);

        when(shipmentRepository.existsByTrackingNumber(anyString())).thenReturn(false);
        when(shipmentRepository.save(any(Shipment.class))).thenAnswer(invocation -> {
            Shipment s = invocation.getArgument(0);
            s.setId(101L);
            return s;
        });

        ShipmentResponse response = shipmentService.createShipment(request, 1L);

        assertNotNull(response);
        assertEquals(101L, response.getId());
        assertTrue(response.getTrackingNumber().startsWith("SD"));
        assertEquals(ShipmentStatus.BOOKED, response.getShipmentStatus());
        verify(eventPublisher, times(1)).publishShipmentCreated(any(ShipmentCreatedEvent.class));
    }

    @Test
    @DisplayName("Test 2: Customer Authorization Isolation (Cannot view other customer's shipment)")
    void testCustomerAuthorizationIsolation() {
        when(shipmentRepository.findById(101L)).thenReturn(Optional.of(sampleShipment));

        // Customer ID 2 tries to access shipment belonging to Customer ID 1
        assertThrows(AccessDeniedException.class, () ->
                shipmentService.getShipmentById(101L, 2L, "CUSTOMER")
        );

        // Same customer ID 1 accessing -> succeeds
        ShipmentResponse response = shipmentService.getShipmentById(101L, 1L, "CUSTOMER");
        assertNotNull(response);
        assertEquals("SDTEST12345", response.getTrackingNumber());
    }

    @Test
    @DisplayName("Test 3: Admin Can Access Any Shipment")
    void testAdminCanAccessAnyShipment() {
        when(shipmentRepository.findById(101L)).thenReturn(Optional.of(sampleShipment));

        ShipmentResponse response = shipmentService.getShipmentById(101L, 999L, "ADMIN");
        assertNotNull(response);
        assertEquals("SDTEST12345", response.getTrackingNumber());
    }

    @Test
    @DisplayName("Test 4: Update Shipment Status")
    void testUpdateShipmentStatus() {
        when(shipmentRepository.findById(101L)).thenReturn(Optional.of(sampleShipment));
        when(shipmentRepository.save(any(Shipment.class))).thenReturn(sampleShipment);

        UpdateStatusRequest req = new UpdateStatusRequest(ShipmentStatus.IN_TRANSIT, "Guntur", "In Transit");
        ShipmentResponse response = shipmentService.updateStatus(101L, req);

        assertNotNull(response);
        assertEquals(ShipmentStatus.IN_TRANSIT, response.getShipmentStatus());
    }
}
