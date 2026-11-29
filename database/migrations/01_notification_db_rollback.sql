-- Rollback Migration for notification_db
-- Restores legacy column names (user_id, type, status) and removes is_read.

BEGIN;

DROP INDEX IF EXISTS public.idx_notif_customer;

ALTER TABLE public.notifications
    ALTER COLUMN customer_id DROP NOT NULL,
    ALTER COLUMN tracking_number DROP NOT NULL,
    ALTER COLUMN message DROP NOT NULL,
    ALTER COLUMN notification_type DROP NOT NULL,
    ALTER COLUMN delivery_status DROP NOT NULL,
    ALTER COLUMN created_at DROP NOT NULL;

ALTER TABLE public.notifications
    DROP COLUMN IF EXISTS is_read;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'customer_id'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'user_id'
    ) THEN
        ALTER TABLE public.notifications RENAME COLUMN customer_id TO user_id;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'notification_type'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'type'
    ) THEN
        ALTER TABLE public.notifications RENAME COLUMN notification_type TO type;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'delivery_status'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'notifications' AND column_name = 'status'
    ) THEN
        ALTER TABLE public.notifications RENAME COLUMN delivery_status TO status;
    END IF;
END $$;

COMMIT;
