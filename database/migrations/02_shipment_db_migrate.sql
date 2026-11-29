-- Forward Migration for shipment_db
-- Safely backfills new entity columns from legacy columns on rows 1-3,
-- maps legacy 'CREATED' status to 'BOOKED' so ShipmentStatus enum deserializes cleanly,
-- and adds customer_id index without dropping any legacy columns or deleting data.

BEGIN;

UPDATE public.shipments
SET expected_delivery_date = COALESCE(expected_delivery_date, estimated_delivery),
    package_description = COALESCE(package_description, package_type),
    package_weight = COALESCE(package_weight, weight),
    shipment_date = COALESCE(shipment_date, created_at),
    updated_at = COALESCE(updated_at, created_at),
    customer_id = COALESCE(customer_id, 1),
    shipment_status = CASE WHEN shipment_status = 'CREATED' THEN 'BOOKED' ELSE shipment_status END;

CREATE INDEX IF NOT EXISTS idx_shipment_customer ON public.shipments USING btree (customer_id);

COMMIT;
