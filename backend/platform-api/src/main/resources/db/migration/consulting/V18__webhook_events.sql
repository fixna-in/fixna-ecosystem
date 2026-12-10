-- V18: webhook_events table for idempotent billing event tracking.
-- Restored from standalone consulting-api (see V17 note). In the consolidated
-- platform-api the shared WebhookEvent entity resolves to the platform
-- schema at runtime (platform/V3__create_billing_tables.sql); this
-- consulting-schema table is inert parity infrastructure. Never stores
-- payment credentials.
CREATE TABLE webhook_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(100) NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    error TEXT
);

CREATE INDEX idx_webhook_events_event_id ON webhook_events(event_id);
CREATE INDEX idx_webhook_events_processed_at ON webhook_events(processed_at DESC);
