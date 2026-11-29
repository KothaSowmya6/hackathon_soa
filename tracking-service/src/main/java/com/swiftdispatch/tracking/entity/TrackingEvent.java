package com.swiftdispatch.tracking.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "tracking_events", indexes = {
    @Index(name = "idx_event_tracking", columnList = "trackingNumber"),
    @Index(name = "idx_event_time", columnList = "eventTime")
})
public class TrackingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String trackingNumber;

    private Long shipmentId;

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
    private LocalDateTime eventTime;

    private LocalDateTime estimatedArrival;

    public TrackingEvent() {
    }

    public TrackingEvent(String trackingNumber, Long shipmentId, String currentLocation,
                         Double latitude, Double longitude, String checkpoint,
                         String shipmentStatus, String description,
                         LocalDateTime eventTime, LocalDateTime estimatedArrival) {
        this.trackingNumber = trackingNumber;
        this.shipmentId = shipmentId;
        this.currentLocation = currentLocation;
        this.latitude = latitude;
        this.longitude = longitude;
        this.checkpoint = checkpoint;
        this.shipmentStatus = shipmentStatus;
        this.description = description;
        this.eventTime = eventTime != null ? eventTime : LocalDateTime.now();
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

    public LocalDateTime getEventTime() {
        return eventTime;
    }

    public void setEventTime(LocalDateTime eventTime) {
        this.eventTime = eventTime;
    }

    public LocalDateTime getEstimatedArrival() {
        return estimatedArrival;
    }

    public void setEstimatedArrival(LocalDateTime estimatedArrival) {
        this.estimatedArrival = estimatedArrival;
    }

    // Aliases for backward compatibility
    public String getLocation() {
        return currentLocation;
    }

    public void setLocation(String location) {
        this.currentLocation = location;
    }

    public String getStatus() {
        return shipmentStatus;
    }

    public void setStatus(String status) {
        this.shipmentStatus = status;
    }
}
