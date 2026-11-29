package com.swiftdispatch.tracking.event;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ShipmentCreatedEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long shipmentId;
    private String trackingNumber;
    private Long customerId;
    private String senderName;
    private String senderAddress;
    private String receiverName;
    private String receiverAddress;
    private String packageDescription;
    private String status;
    private LocalDateTime timestamp;
    private LocalDateTime estimatedDelivery;

    public ShipmentCreatedEvent() {
    }

    public ShipmentCreatedEvent(Long shipmentId, String trackingNumber, Long customerId,
                                String senderName, String senderAddress, String receiverName,
                                String receiverAddress, String packageDescription, String status,
                                LocalDateTime timestamp, LocalDateTime estimatedDelivery) {
        this.shipmentId = shipmentId;
        this.trackingNumber = trackingNumber;
        this.customerId = customerId;
        this.senderName = senderName;
        this.senderAddress = senderAddress;
        this.receiverName = receiverName;
        this.receiverAddress = receiverAddress;
        this.packageDescription = packageDescription;
        this.status = status;
        this.timestamp = timestamp;
        this.estimatedDelivery = estimatedDelivery;
    }

    public Long getShipmentId() {
        return shipmentId;
    }

    public void setShipmentId(Long shipmentId) {
        this.shipmentId = shipmentId;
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

    public String getPackageDescription() {
        return packageDescription;
    }

    public void setPackageDescription(String packageDescription) {
        this.packageDescription = packageDescription;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public LocalDateTime getEstimatedDelivery() {
        return estimatedDelivery;
    }

    public void setEstimatedDelivery(LocalDateTime estimatedDelivery) {
        this.estimatedDelivery = estimatedDelivery;
    }
}
