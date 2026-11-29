package com.swiftdispatch.tracking.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "current_tracking", indexes = {
    @Index(name = "idx_current_tracking_num", columnList = "trackingNumber", unique = true),
    @Index(name = "idx_current_customer", columnList = "customerId")
})
public class CurrentTracking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 64)
    private String trackingNumber;

    private Long shipmentId;

    private Long customerId;

    @Column(nullable = false)
    private String currentLocation;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    private String checkpoint;

    @Column(nullable = false)
    private String shipmentStatus;

    private String description;

    @Column(nullable = false)
    private LocalDateTime lastUpdated;

    private LocalDateTime estimatedArrival;

    public CurrentTracking() {
    }

    public CurrentTracking(String trackingNumber, Long shipmentId, Long customerId,
                           String currentLocation, Double latitude, Double longitude,
                           String checkpoint, String shipmentStatus, String description,
                           LocalDateTime lastUpdated, LocalDateTime estimatedArrival) {
        this.trackingNumber = trackingNumber;
        this.shipmentId = shipmentId;
        this.customerId = customerId;
        this.currentLocation = currentLocation;
        this.latitude = latitude;
        this.longitude = longitude;
        this.checkpoint = checkpoint;
        this.shipmentStatus = shipmentStatus;
        this.description = description;
        this.lastUpdated = lastUpdated != null ? lastUpdated : LocalDateTime.now();
        this.estimatedArrival = estimatedArrival;
    }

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

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public LocalDateTime getEstimatedArrival() {
        return estimatedArrival;
    }

    public void setEstimatedArrival(LocalDateTime estimatedArrival) {
        this.estimatedArrival = estimatedArrival;
    }
}
