-- V5: Central Fixna identity -- server-side sessions, central tenant registry,
-- memberships, product entitlements, product-scoped roles, invitations, audit.
--
-- Additive only: reuses platform.users (V1, including google_id). Existing
-- product-module tables are untouched; module-scope user/tenant UUIDs remain
-- module-owned and are linked to central tenants during onboarding (see
-- FIXNA_TENANT_ARCHITECTURE.md). No data rewrite, no destructive changes.
-- Runs in the platform schema (Flyway default-schema=platform).

-- Server-side central sessions. Only SHA-256(token) is stored; the raw
-- FIXNA_SESSION cookie value never reaches the database.
CREATE TABLE user_sessions (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID NOT NULL REFERENCES users(id),
    token_hash       VARCHAR(64) NOT NULL UNIQUE,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ip_address       VARCHAR(64),
    user_agent       VARCHAR(512),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_activity_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at       TIMESTAMP WITH TIME ZONE,
    CONSTRAINT ck_user_sessions_status CHECK (status IN ('ACTIVE','REVOKED','EXPIRED'))
);
CREATE INDEX idx_user_sessions_user ON user_sessions(user_id);
CREATE INDEX idx_user_sessions_token_hash ON user_sessions(token_hash);
CREATE INDEX idx_user_sessions_expires ON user_sessions(expires_at);

CREATE TABLE tenants (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_code  VARCHAR(64) NOT NULL UNIQUE,
    tenant_name  VARCHAR(255) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_by   UUID REFERENCES users(id),
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_tenants_status CHECK (status IN ('ACTIVE','SUSPENDED','DISABLED'))
);
CREATE INDEX idx_tenants_status ON tenants(status);

CREATE TABLE products (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_code VARCHAR(64) NOT NULL UNIQUE,
    product_name VARCHAR(255) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_products_status CHECK (status IN ('ACTIVE','DISABLED'))
);

INSERT INTO products (product_code, product_name, status) VALUES
    ('PLATFORM',          'Fixna Platform',    'ACTIVE'),
    ('LOCALBOOST',        'LocalBoost',        'ACTIVE'),
    ('CONSULTING',        'Consulting',        'ACTIVE'),
    ('HOSPITALITY',       'Hospitality',       'ACTIVE'),
    ('WEBSITE_AUDIT',     'Website Audit',     'ACTIVE'),
    ('INVOICE_ASSISTANT', 'Invoice Assistant', 'ACTIVE')
ON CONFLICT (product_code) DO NOTHING;

CREATE TABLE tenant_memberships (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID NOT NULL REFERENCES tenants(id),
    user_id    UUID NOT NULL REFERENCES users(id),
    status     VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    joined_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_tenant_memberships_tenant_user UNIQUE (tenant_id, user_id),
    CONSTRAINT ck_tenant_memberships_status CHECK (status IN ('ACTIVE','SUSPENDED','REVOKED'))
);
CREATE INDEX idx_tenant_memberships_user ON tenant_memberships(user_id);
CREATE INDEX idx_tenant_memberships_tenant ON tenant_memberships(tenant_id);

CREATE TABLE tenant_product_entitlements (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id           UUID NOT NULL REFERENCES tenants(id),
    product_id          UUID NOT NULL REFERENCES products(id),
    entitlement_status  VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    effective_from      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    effective_until     TIMESTAMP WITH TIME ZONE,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_tenant_product UNIQUE (tenant_id, product_id),
    CONSTRAINT ck_entitlement_status CHECK (entitlement_status IN ('ACTIVE','DISABLED','EXPIRED','TRIAL'))
);
CREATE INDEX idx_entitlements_tenant ON tenant_product_entitlements(tenant_id);
CREATE INDEX idx_entitlements_product ON tenant_product_entitlements(product_id);

-- Product-scoped roles per membership. role_code is one of
-- OWNER/ADMIN/MANAGER/MEMBER/VIEWER (validated in the service layer).
CREATE TABLE tenant_membership_roles (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    membership_id UUID NOT NULL REFERENCES tenant_memberships(id) ON DELETE CASCADE,
    product_id    UUID NOT NULL REFERENCES products(id),
    role_code     VARCHAR(32) NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_membership_product_role UNIQUE (membership_id, product_id, role_code)
);
CREATE INDEX idx_membership_roles_membership ON tenant_membership_roles(membership_id);

CREATE TABLE tenant_invitations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id           UUID NOT NULL REFERENCES tenants(id),
    product_id          UUID REFERENCES products(id),
    invited_email       VARCHAR(320) NOT NULL,
    token_hash          VARCHAR(64) NOT NULL UNIQUE,
    role_code           VARCHAR(32) NOT NULL DEFAULT 'MEMBER',
    invitation_status   VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    expires_at          TIMESTAMP WITH TIME ZONE NOT NULL,
    accepted_at         TIMESTAMP WITH TIME ZONE,
    accepted_by_user_id UUID REFERENCES users(id),
    invited_by          UUID REFERENCES users(id),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_invitations_status CHECK (invitation_status IN ('PENDING','ACCEPTED','EXPIRED','REVOKED'))
);
CREATE INDEX idx_invitations_email ON tenant_invitations(invited_email);
CREATE INDEX idx_invitations_tenant ON tenant_invitations(tenant_id);

CREATE TABLE identity_audit_events (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID REFERENCES users(id),
    tenant_id    UUID REFERENCES tenants(id),
    event_type   VARCHAR(64) NOT NULL,
    product_code VARCHAR(64),
    request_id   VARCHAR(64),
    detail       JSONB,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_identity_audit_user ON identity_audit_events(user_id);
CREATE INDEX idx_identity_audit_type ON identity_audit_events(event_type);
CREATE INDEX idx_identity_audit_created ON identity_audit_events(created_at);

-- Re-assert platform_user DML on the new tables (same pattern as V4).
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'platform_user') THEN
        GRANT USAGE ON SCHEMA platform TO platform_user;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA platform TO platform_user;
        GRANT SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA platform TO platform_user;
        REVOKE TRUNCATE, REFERENCES, TRIGGER ON ALL TABLES IN SCHEMA platform FROM platform_user;
        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA platform
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO platform_user;
        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA platform
            GRANT SELECT, UPDATE ON SEQUENCES TO platform_user;
        RAISE NOTICE 'platform_user DML grants ensured on schema platform (V5)';
    ELSE
        RAISE NOTICE 'platform_user role not present; skipping DML grants (single-user mode)';
    END IF;
END $$;
