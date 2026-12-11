-- V6: Product discovery metadata + central product-access requests.
--
-- Additive only. Adds discovery-safe display columns to the existing
-- platform.products registry (V5) and the product_access_requests table used
-- by the Request Assistance workflow. No existing table/data is rewritten.
-- Runs in the platform schema (Flyway default-schema=platform).

ALTER TABLE products ADD COLUMN IF NOT EXISTS tagline       VARCHAR(320);
ALTER TABLE products ADD COLUMN IF NOT EXISTS description   TEXT;
ALTER TABLE products ADD COLUMN IF NOT EXISTS status_note   VARCHAR(500);
ALTER TABLE products ADD COLUMN IF NOT EXISTS product_url   VARCHAR(512);
ALTER TABLE products ADD COLUMN IF NOT EXISTS sort_order    INTEGER NOT NULL DEFAULT 0;

-- Verified production URLs (README domain table). PLATFORM is the corporate
-- surface and is intentionally not a switcher target (sort_order 99).
UPDATE products SET
    tagline     = 'Grow your local business with smarter campaigns',
    description = 'Campaigns, businesses, leads and analytics for local businesses, with advisory AI recommendations you approve.',
    status_note = 'Advertising-platform execution currently uses simulated (mock) adapters — no live ad spend occurs.',
    product_url = 'https://app.fixna.in/',
    sort_order  = 10
WHERE product_code = 'LOCALBOOST';

UPDATE products SET
    tagline     = 'Consulting delivery in one clear workspace',
    description = 'Clients, projects, meetings, proposals and invoicing for consulting practices, with a client portal.',
    status_note = 'Early access. Payment recording only (no payment gateway); AI drafting is advisory and requires human review.',
    product_url = 'https://consulting.fixna.in/',
    sort_order  = 20
WHERE product_code = 'CONSULTING';

UPDATE products SET
    tagline     = 'Automated website audits with evidence-based findings',
    description = 'Technical SEO, performance, accessibility and security checks with prioritized remediation guidance.',
    status_note = 'Publicly available.',
    product_url = 'https://websiteaudit.fixna.in/',
    sort_order  = 30
WHERE product_code = 'WEBSITE_AUDIT';

UPDATE products SET
    tagline     = 'Invoices and receipts into structured, reviewable records',
    description = 'Private PDF intake and extraction with field-level confidence and CSV/JSON export.',
    status_note = 'Publicly available.',
    product_url = 'https://invoice.fixna.in/',
    sort_order  = 40
WHERE product_code = 'INVOICE_ASSISTANT';

UPDATE products SET
    tagline     = 'Hospitality operations, in development',
    description = 'A configurable platform for hotel and hospitality operations. Operational modules are being built.',
    status_note = 'Early access — onboarding available; operational features are planned, not yet live.',
    product_url = 'https://hospitality.fixna.in/',
    sort_order  = 50
WHERE product_code = 'HOSPITALITY';

UPDATE products SET
    tagline     = 'Fixna',
    description = 'The Fixna corporate site and product directory.',
    status_note = NULL,
    product_url = 'https://fixna.in/',
    sort_order  = 99
WHERE product_code = 'PLATFORM';

CREATE TABLE product_access_requests (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL REFERENCES users(id),
    product_id        UUID NOT NULL REFERENCES products(id),
    tenant_id         UUID REFERENCES tenants(id),
    request_type      VARCHAR(32) NOT NULL,
    organization_name VARCHAR(255),
    contact_name      VARCHAR(120) NOT NULL,
    contact_email     VARCHAR(320) NOT NULL,
    phone             VARCHAR(40),
    message           TEXT NOT NULL,
    consent           BOOLEAN NOT NULL DEFAULT FALSE,
    status            VARCHAR(24) NOT NULL DEFAULT 'SUBMITTED',
    assigned_to       UUID REFERENCES users(id),
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_access_requests_type CHECK (request_type IN (
        'PRODUCT_ONBOARDING','PRODUCT_ACCESS','PRODUCT_INFORMATION',
        'PRICING_ENQUIRY','TECHNICAL_ASSISTANCE','OTHER')),
    CONSTRAINT ck_access_requests_status CHECK (status IN (
        'SUBMITTED','UNDER_REVIEW','NEEDS_INFORMATION',
        'APPROVED','REJECTED','CLOSED'))
);
CREATE INDEX idx_access_requests_user ON product_access_requests(user_id);
CREATE INDEX idx_access_requests_user_product_status
    ON product_access_requests(user_id, product_id, status);
CREATE INDEX idx_access_requests_status ON product_access_requests(status);

-- Re-assert platform_user DML (same pattern as V4/V5).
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
        RAISE NOTICE 'platform_user DML grants ensured on schema platform (V6)';
    ELSE
        RAISE NOTICE 'platform_user role not present; skipping DML grants (single-user mode)';
    END IF;
END $$;
