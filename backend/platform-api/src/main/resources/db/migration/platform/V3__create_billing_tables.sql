-- Platform schema: shared billing tables for the fixna-platform-common
-- entities Subscription / WebhookEvent (consolidated platform-api).
-- Tables are created unqualified; Flyway runs this location with
-- default-schema=platform, so they land in the platform schema.
-- Hibernate resolves the (intentionally unqualified) shared billing
-- entities via hibernate.default_schema=platform (application.yml), so
-- ddl-auto=validate finds platform.subscriptions / platform.webhook_events
-- at boot. No FK to any module tenants table: tenant_id is a plain UUID,
-- because consulting/localboost/hospitality tenant ids live in their own
-- schemas. Never stores payment credentials.
CREATE TABLE subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL UNIQUE,
    plan_code VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL,
    starts_at TIMESTAMPTZ,
    ends_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_subscriptions_tenant ON subscriptions(tenant_id);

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
