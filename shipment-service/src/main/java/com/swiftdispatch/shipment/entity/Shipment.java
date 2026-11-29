package com.swiftdispatch.shipment.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "shipments", indexes = {
    @Index(name = "idx_shipment_tracking", columnList = "trackingNumber", unique = true),
    @Index(name = "idx_shipment_customer", columnList = "customerId")
})
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 64)
    private String trackingNumber;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private String senderName;

    @Column(nullable = false)
    private String senderAddress;

    @Column(nullable = false)
    private String senderPhone;

    @Column(nullable = false)
    private String receiverName;

    @Column(nullable = false)
    private String receiverAddress;

    @Column(nullable = false)
    private String receiverPhone;

    private String packageDescription;

    private Double packageWeight;

    private LocalDateTime shipmentDate;

    private LocalDateTime expectedDeliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShipmentStatus shipmentStatus = ShipmentStatus.BOOKED;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Shipment() {
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.shipmentDate == null) {
            this.shipmentDate = LocalDateTime.now();
        }
        if (this.expectedDeliveryDate == null) {
            this.expectedDeliveryDate = LocalDateTime.now().plusDays(3);
        }
        if (this.shipmentStatus == null) {
            this.shipmentStatus = ShipmentStatus.BOOKED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // Standard Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderAddress() {
        return senderAddress;
    }

    public void setSenderAddress(String senderAddress) {
        this.senderAddress = senderAddress;
    }

    public String getSenderPhone() {
        return senderPhone;
    }

    public void setSenderPhone(String senderPhone) {
        this.senderPhone = senderPhone;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getReceiverAddress() {
        return receiverAddress;
    }

    public void setReceiverAddress(String receiverAddress) {
        this.receiverAddress = receiverAddress;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public String getPackageDescription() {
        return packageDescription;
    }

    public void setPackageDescription(String packageDescription) {
        this.packageDescription = packageDescription;
    }

    public Double getPackageWeight() {
        return packageWeight;
    }

    public void setPackageWeight(Double packageWeight) {
        this.packageWeight = packageWeight;
    }

    public LocalDateTime getShipmentDate() {
        return shipmentDate;
    }

    public void setShipmentDate(LocalDateTime shipmentDate) {
        this.shipmentDate = shipmentDate;
    }

    public LocalDateTime getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public void setExpectedDeliveryDate(LocalDateTime expectedDeliveryDate) {
        this.expectedDeliveryDate = expectedDeliveryDate;
    }

    public ShipmentStatus getShipmentStatus() {
        return shipmentStatus;
    }

    public void setShipmentStatus(ShipmentStatus shipmentStatus) {
        this.shipmentStatus = shipmentStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    // Backward-compatibility aliases for legacy callers
    public String getSourceAddress() {
        return senderAddress;
    }

    public void setSourceAddress(String sourceAddress) {
        this.senderAddress = sourceAddress;
    }

    public String getDestinationAddress() {
        return receiverAddress;
    }

    public void setDestinationAddress(String destinationAddress) {
        this.receiverAddress = destinationAddress;
    }

    public String getPackageType() {
        return packageDescription;
    }

    public void setPackageType(String packageType) {
        this.packageDescription = packageType;
    }

    public Double getWeight() {
        return packageWeight;
    }

    public void setWeight(Double weight) {
        this.packageWeight = weight;
    }

    public String getStatus() {
        return shipmentStatus != null ? shipmentStatus.name() : null;
    }

    public void setStatus(String status) {
        if (status != null) {
            try {
                this.shipmentStatus = ShipmentStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                this.shipmentStatus = ShipmentStatus.BOOKED;
            }
        }
    }

    public LocalDateTime getEstimatedDelivery() {
        return expectedDeliveryDate;
    }

    public void setEstimatedDelivery(LocalDateTime estimatedDelivery) {
        this.expectedDeliveryDate = estimatedDelivery;
    }
}
