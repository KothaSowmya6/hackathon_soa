package com.swiftdispatch.shipment.dto;

import com.swiftdispatch.shipment.entity.ShipmentStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateStatusRequest {

    @NotNull(message = "Status is required")
    private ShipmentStatus status;

    private String location;
    private String description;

    public UpdateStatusRequest() {
    }

    public UpdateStatusRequest(ShipmentStatus status, String location, String description) {
        this.status = status;
        this.location = location;
        this.description = description;
    }

    public ShipmentStatus getStatus() {
        return status;
    }

    public void setStatus(ShipmentStatus status) {
        this.status = status;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
