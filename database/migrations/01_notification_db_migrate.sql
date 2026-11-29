-- Forward Migration for notification_db
-- Aligns legacy table columns (user_id, type, status) with Notification entity
-- (customer_id, notification_type, delivery_status, is_read) without data loss.

BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'user_id'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'customer_id'
    ) THEN
        ALTER TABLE public.notifications RENAME COLUMN user_id TO customer_id;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'type'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'notification_type'
    ) THEN
        ALTER TABLE public.notifications RENAME COLUMN type TO notification_type;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'status'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'delivery_status'
    ) THEN
        ALTER TABLE public.notifications RENAME COLUMN status TO delivery_status;
    END IF;
END $$;

ALTER TABLE public.notifications
    ADD COLUMN IF NOT EXISTS is_read boolean NOT NULL DEFAULT false;

UPDATE public.notifications
SET customer_id = COALESCE(customer_id, 1),
    notification_type = COALESCE(notification_type, 'SHIPMENT_UPDATE'),
    delivery_status = COALESCE(delivery_status, 'SKIPPED'),
    created_at = COALESCE(created_at, NOW());

ALTER TABLE public.notifications
    ALTER COLUMN customer_id SET NOT NULL,
    ALTER COLUMN tracking_number SET NOT NULL,
    ALTER COLUMN message SET NOT NULL,
    ALTER COLUMN notification_type SET NOT NULL,
    ALTER COLUMN delivery_status SET NOT NULL,
    ALTER COLUMN created_at SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_notif_customer ON public.notifications USING btree (customer_id);
CREATE INDEX IF NOT EXISTS idx_notif_tracking ON public.notifications USING btree (tracking_number);
CREATE INDEX IF NOT EXISTS idx_notif_created ON public.notifications USING btree (created_at);

COMMIT;
