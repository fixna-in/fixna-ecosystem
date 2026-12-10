-- V17: subscriptions table for billing (from fixna-platform-common).
-- Restored from standalone consulting-api so the consulting Flyway history
-- stays gapless (V15 -> V17 -> V18 -> V19). In the consolidated platform-api
-- the shared Subscription entity is schema-qualified at runtime to the
-- platform schema (hibernate.default_schema=platform +
-- platform/V3__create_billing_tables.sql); this consulting-schema table is
-- retained for migration-history parity with consulting-api and is inert.
CREATE TABLE subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) UNIQUE,
    plan_code VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL,
    starts_at TIMESTAMPTZ,
    ends_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_subscriptions_tenant ON subscriptions(tenant_id);
