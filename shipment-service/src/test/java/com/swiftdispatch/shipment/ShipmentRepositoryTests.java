package com.swiftdispatch.shipment;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.swiftdispatch.shipment.entity.Shipment;
import com.swiftdispatch.shipment.entity.ShipmentStatus;
import com.swiftdispatch.shipment.repository.ShipmentRepository;

@SpringBootTest
@Transactional
class ShipmentRepositoryTests {

    @Autowired
    private ShipmentRepository shipmentRepository;

    private Shipment buildShipment(String trackingNumber, Long customerId) {
        Shipment s = new Shipment();
        s.setTrackingNumber(trackingNumber);
        s.setCustomerId(customerId);
        s.setSenderName("Sender");
        s.setSenderAddress("Vijayawada");
        s.setSenderPhone("+919000000001");
        s.setReceiverName("Receiver");
        s.setReceiverAddress("Markapur");
        s.setReceiverPhone("+919000000002");
        s.setPackageWeight(2.0);
        s.setShipmentStatus(ShipmentStatus.BOOKED);
        return s;
    }

    @Test
    @DisplayName("Save shipment sets timestamps and expectedDeliveryDate automatically")
    void saveShipment_PopulatesLifecycleFields() {
        Shipment saved = shipmentRepository.saveAndFlush(buildShipment("SDDBTEST01", 10L));
        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertNotNull(saved.getExpectedDeliveryDate());
        assertTrue(shipmentRepository.existsByTrackingNumber("SDDBTEST01"));
    }

    @Test
    @DisplayName("Duplicate tracking number violates unique constraint")
    void duplicateTrackingNumber_ThrowsException() {
        shipmentRepository.saveAndFlush(buildShipment("SDDUP9999", 10L));
        assertThrows(DataIntegrityViolationException.class,
                () -> shipmentRepository.saveAndFlush(buildShipment("SDDUP9999", 11L)));
    }
}
