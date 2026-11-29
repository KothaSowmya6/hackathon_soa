package com.swiftdispatch.shipment.entity;

public enum ShipmentStatus {
    BOOKED,
    PICKED_UP,
    IN_TRANSIT,
    ARRIVED_AT_HUB,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED_DELIVERY,
    CANCELLED
}
