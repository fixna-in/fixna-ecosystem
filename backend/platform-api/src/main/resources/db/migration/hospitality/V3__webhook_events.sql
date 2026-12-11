-- V3: webhook_events table for idempotent billing event tracking.
-- The shared WebhookEvent entity is on the hospitality component-scan path
-- (in.fixna.platform.billing), so Hibernate validates this table at startup
-- (ddl-auto: validate). Inert infrastructure for the shared entity.
-- Never stores payment credentials.
CREATE TABLE hospitality.webhook_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(100) NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    error TEXT
);

CREATE INDEX idx_webhook_events_event_id ON webhook_events(event_id);
CREATE INDEX idx_webhook_events_processed_at ON webhook_events(processed_at DESC);