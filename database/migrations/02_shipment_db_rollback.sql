-- Rollback Migration for shipment_db
-- Restores legacy status 'CREATED' on pre-existing rows SDD63EF149 and SD449499F2
-- and restores NULL customer_id on legacy rows 1-3.

BEGIN;

DROP INDEX IF EXISTS public.idx_shipment_customer;

UPDATE public.shipments
SET shipment_status = 'CREATED'
WHERE tracking_number IN ('SDD63EF149', 'SD449499F2')
  AND shipment_status = 'BOOKED';

UPDATE public.shipments
SET customer_id = NULL
WHERE tracking_number IN ('SDD63EF149', 'SD449499F2', 'SD97B6B245');

COMMIT;
