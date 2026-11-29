-- Index verification for tracking_db (non-destructive)
BEGIN;

CREATE INDEX IF NOT EXISTS idx_current_customer ON public.current_tracking USING btree (customer_id);
CREATE INDEX IF NOT EXISTS idx_event_tracking ON public.tracking_events USING btree (tracking_number);
CREATE INDEX IF NOT EXISTS idx_event_time ON public.tracking_events USING btree (event_time);

COMMIT;
