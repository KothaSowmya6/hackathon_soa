package com.swiftdispatch.notification.event;

import java.io.Serializable;
import java.time.LocalDateTime;

public class TrackingUpdatedEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private String trackingNumber;
    private Long shipmentId;
    private Long customerId;
    private String currentLocation;
    private Double latitude;
    private Double longitude;
    private String checkpoint;
    private String shipmentStatus;
    private String description;
    private LocalDateTime timestamp;
    private LocalDateTime estimatedArrival;

    public TrackingUpdatedEvent() {
    }

    public TrackingUpdatedEvent(String trackingNumber, Long shipmentId, Long customerId,
                                String currentLocation, Double latitude, Double longitude,
                                String checkpoint, String shipmentStatus, String description,
                                LocalDateTime timestamp, LocalDateTime estimatedArrival) {
        this.trackingNumber = trackingNumber;
        this.shipmentId = shipmentId;
        this.customerId = customerId;
        this.currentLocation = currentLocation;
        this.latitude = latitude;
        this.longitude = longitude;
        this.checkpoint = checkpoint;
        this.shipmentStatus = shipmentStatus;
        this.description = description;
        this.timestamp = timestamp;
        this.estimatedArrival = estimatedArrival;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public Long getShipmentId() {
        return shipmentId;
    }

    public void setShipmentId(Long shipmentId) {
        this.shipmentId = shipmentId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getCurrentLocation() {
        return currentLocation;
    }

    public void setCurrentLocation(String currentLocation) {
        this.currentLocation = currentLocation;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getCheckpoint() {
        return checkpoint;
    }

    public void setCheckpoint(String checkpoint) {
        this.checkpoint = checkpoint;
    }

    public String getShipmentStatus() {
        return shipmentStatus;
    }

    public void setShipmentStatus(String shipmentStatus) {
        this.shipmentStatus = shipmentStatus;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public LocalDateTime getEstimatedArrival() {
        return estimatedArrival;
    }

    public void setEstimatedArrival(LocalDateTime estimatedArrival) {
        this.estimatedArrival = estimatedArrival;
    }
}
