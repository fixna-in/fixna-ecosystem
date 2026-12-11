-- V12: Fully-central auth re-key (CENTRAL_AUTH_PROGRESS.md Chunk 4, Option 2).
--
-- InvoiceAssistant product-level auth is deleted (AuthController, module JWTs,
-- refresh tokens). The module TenantContext now carries CENTRAL tenant/user
-- UUIDs (populated by CentralProductContextFilter from the central
-- entitlement). Every invoiceassistant table that references module tenant/user
-- ids is re-keyed module -> central via:
--   invoiceassistant.tenant_memberships.tenant_id -> invoiceassistant.users.email
--     -> platform.users.email -> platform.tenant_memberships (ACTIVE)
--     -> central tenant_id
--   invoiceassistant.users.id -> invoiceassistant.users.email
--     -> platform.users.email -> central user_id
-- Rows that cannot be mapped are NEVER dropped silently: they keep their
-- module ids, the FKs to the module identity tables are dropped (the FKs to
-- platform.tenants/platform.users are NOT created — cross-schema FKs would
-- couple schema lifecycles; integrity is app-level via the central context,
-- audited by the validation queries at the bottom).
--
-- Module identity tables (users, tenants, tenant_memberships) are ARCHIVED
-- (renamed *_legacy_module_auth), not dropped: the password hashes stay
-- available for migration auditing. (audit_logs has its identity FKs dropped
-- in step 3 like the other domain tables -- its tenant_id/user_id are
-- re-keyed to central ids -- so nothing references the archived tables.)
-- refresh_tokens is dropped: module refresh tokens are dead credentials
-- under fully-central auth (central FIXNA_SESSION only).
--
-- Tables re-keyed here:
--   invoice_records              (tenant_id, created_by_user_id)
--   invoice_record_lines         (tenant_id)
--   invoice_documents            (tenant_id, uploaded_by_user_id)
--   invoice_document_extractions (tenant_id, approved_by_user_id)
--   invoice_document_fields      (tenant_id, confirmed_by_user_id)
--   invoice_document_jobs        (tenant_id)
--   tenant_quotas                (tenant_id)
--   subscriptions                (tenant_id)
--   audit_logs                   (tenant_id, user_id)
--
-- FK constraint names follow PostgreSQL's default <table>_<column>_fkey
-- (created inline in V1-V9). DROP ... IF EXISTS keeps the migration safe on
-- partially-applied databases.

-- 1. Drop dead module refresh tokens (entity deleted in Chunk 4).
DROP TABLE IF EXISTS invoiceassistant.refresh_tokens;

-- 2. Build deterministic module -> central mappings.
--    Multiple module tenants/memberships may converge on one central tenant;
--    DISTINCT ON keeps one deterministic mapping per module tenant, and the
--    same for module user -> central user (email match is unique on both
--    sides: invoiceassistant.users.email UNIQUE, platform.users.email UNIQUE).
CREATE TEMP TABLE ia_central_tenant_map AS
SELECT DISTINCT ON (mt.id)
    mt.id AS module_tenant_id,
    pm.tenant_id AS central_tenant_id
FROM invoiceassistant.tenants mt
JOIN invoiceassistant.tenant_memberships mm ON mm.tenant_id = mt.id
JOIN invoiceassistant.users mu ON mu.id = mm.user_id
JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
JOIN platform.tenant_memberships pm
  ON pm.user_id = pu.id AND pm.status = 'ACTIVE'
ORDER BY mt.id, pm.tenant_id;

CREATE TEMP TABLE ia_central_user_map AS
SELECT mu.id AS module_user_id, pu.id AS central_user_id
FROM invoiceassistant.users mu
JOIN platform.users pu ON lower(pu.email) = lower(mu.email);

-- 3. Drop the FKs from domain tables into the module identity tables FIRST.
--    The re-key UPDATEs below write CENTRAL tenant/user ids, which are not
--    present in the module tenants/users tables; running them while the FKs
--    are still active fails with a foreign-key violation on any populated
--    database (it only passed on empty ones). No replacement constraints
--    are created -- integrity is app-level (ids come only from
--    CentralProductContextFilter).
--    NOTE vs hospitality V6: a CHECK ... IN (SELECT ...) constraint is
--    illegal in PostgreSQL ("cannot use subquery in check constraint"), so
--    no replacement constraint is added here.
ALTER TABLE invoiceassistant.invoice_records
    DROP CONSTRAINT IF EXISTS invoice_records_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS invoice_records_created_by_user_id_fkey;
ALTER TABLE invoiceassistant.invoice_record_lines
    DROP CONSTRAINT IF EXISTS invoice_record_lines_tenant_id_fkey;
ALTER TABLE invoiceassistant.invoice_documents
    DROP CONSTRAINT IF EXISTS invoice_documents_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS invoice_documents_uploaded_by_user_id_fkey;
ALTER TABLE invoiceassistant.invoice_document_extractions
    DROP CONSTRAINT IF EXISTS invoice_document_extractions_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS invoice_document_extractions_approved_by_user_id_fkey;
ALTER TABLE invoiceassistant.invoice_document_fields
    DROP CONSTRAINT IF EXISTS invoice_document_fields_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS invoice_document_fields_confirmed_by_user_id_fkey;
ALTER TABLE invoiceassistant.invoice_document_jobs
    DROP CONSTRAINT IF EXISTS invoice_document_jobs_tenant_id_fkey;
ALTER TABLE invoiceassistant.tenant_quotas
    DROP CONSTRAINT IF EXISTS tenant_quotas_tenant_id_fkey;
ALTER TABLE invoiceassistant.subscriptions
    DROP CONSTRAINT IF EXISTS subscriptions_tenant_id_fkey;
ALTER TABLE invoiceassistant.audit_logs
    DROP CONSTRAINT IF EXISTS audit_logs_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS audit_logs_user_id_fkey;

-- 4. Re-key domain tables (tenant_id first, then the user references).
UPDATE invoiceassistant.invoice_records ir
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE ir.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.invoice_records ir
SET created_by_user_id = m.central_user_id
FROM ia_central_user_map m
WHERE ir.created_by_user_id = m.module_user_id;

UPDATE invoiceassistant.invoice_record_lines irl
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE irl.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.invoice_documents idc
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE idc.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.invoice_documents idc
SET uploaded_by_user_id = m.central_user_id
FROM ia_central_user_map m
WHERE idc.uploaded_by_user_id = m.module_user_id;

UPDATE invoiceassistant.invoice_document_extractions ide
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE ide.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.invoice_document_extractions ide
SET approved_by_user_id = m.central_user_id
FROM ia_central_user_map m
WHERE ide.approved_by_user_id = m.module_user_id;

UPDATE invoiceassistant.invoice_document_fields idf
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE idf.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.invoice_document_fields idf
SET confirmed_by_user_id = m.central_user_id
FROM ia_central_user_map m
WHERE idf.confirmed_by_user_id = m.module_user_id;

UPDATE invoiceassistant.invoice_document_jobs idj
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE idj.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.tenant_quotas tq
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE tq.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.subscriptions s
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE s.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.audit_logs al
SET tenant_id = m.central_tenant_id
FROM ia_central_tenant_map m
WHERE al.tenant_id = m.module_tenant_id;

UPDATE invoiceassistant.audit_logs al
SET user_id = m.central_user_id
FROM ia_central_user_map m
WHERE al.user_id = m.module_user_id;

-- 5. Archive module identity tables (never drop silently).
--    Order matters for FKs: memberships -> users/tenants, domain tables
--    (FKs dropped above), audit_logs -> tenants/users (all follow renames).
ALTER TABLE IF EXISTS invoiceassistant.tenant_memberships RENAME TO tenant_memberships_legacy_module_auth;
ALTER TABLE IF EXISTS invoiceassistant.users            RENAME TO users_legacy_module_auth;
ALTER TABLE IF EXISTS invoiceassistant.tenants          RENAME TO tenants_legacy_module_auth;

COMMENT ON TABLE invoiceassistant.users_legacy_module_auth IS
    'Archived in invoiceassistant V12 (fully-central auth, Chunk 4). Module passwords are dead; identity lives in platform.users. Retained for migration audit; drop in a future cleanup migration.';
COMMENT ON TABLE invoiceassistant.tenants_legacy_module_auth IS
    'Archived in invoiceassistant V12 (fully-central auth, Chunk 4). Module tenant ids survive only as FK targets for unmappable audit rows (see validation queries).';
COMMENT ON TABLE invoiceassistant.tenant_memberships_legacy_module_auth IS
    'Archived in invoiceassistant V12 (fully-central auth, Chunk 4). Authorization lives in platform.tenant_memberships + tenant entitlements.';

-- 6. Validation (run manually / in CI; run AFTER this migration):
--    Domain rows still pointing at module tenants (unmappable leftovers):
--      SELECT 'invoice_records' AS tbl, count(*) FROM invoiceassistant.invoice_records
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_record_lines', count(*) FROM invoiceassistant.invoice_record_lines
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_documents', count(*) FROM invoiceassistant.invoice_documents
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_document_extractions', count(*) FROM invoiceassistant.invoice_document_extractions
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_document_fields', count(*) FROM invoiceassistant.invoice_document_fields
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_document_jobs', count(*) FROM invoiceassistant.invoice_document_jobs
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'tenant_quotas', count(*) FROM invoiceassistant.tenant_quotas
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'subscriptions', count(*) FROM invoiceassistant.subscriptions
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'audit_logs', count(*) FROM invoiceassistant.audit_logs
--        WHERE tenant_id IN (SELECT id FROM invoiceassistant.tenants_legacy_module_auth);
--    Domain rows still pointing at module users (unmappable leftovers):
--      SELECT 'invoice_records.created_by', count(*) FROM invoiceassistant.invoice_records
--        WHERE created_by_user_id IN (SELECT id FROM invoiceassistant.users_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_documents.uploaded_by', count(*) FROM invoiceassistant.invoice_documents
--        WHERE uploaded_by_user_id IN (SELECT id FROM invoiceassistant.users_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_document_extractions.approved_by', count(*) FROM invoiceassistant.invoice_document_extractions
--        WHERE approved_by_user_id IN (SELECT id FROM invoiceassistant.users_legacy_module_auth)
--      UNION ALL
--      SELECT 'invoice_document_fields.confirmed_by', count(*) FROM invoiceassistant.invoice_document_fields
--        WHERE confirmed_by_user_id IN (SELECT id FROM invoiceassistant.users_legacy_module_auth)
--      UNION ALL
--      SELECT 'audit_logs.user', count(*) FROM invoiceassistant.audit_logs
--        WHERE user_id IN (SELECT id FROM invoiceassistant.users_legacy_module_auth);
--    Module users with NO central user (by email):
--      SELECT mu.id, mu.email FROM invoiceassistant.users_legacy_module_auth mu
--      LEFT JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
--      WHERE pu.id IS NULL;
--    Module tenants with NO central mapping:
--      SELECT mt.id, mt.name FROM invoiceassistant.tenants_legacy_module_auth mt
--      LEFT JOIN invoiceassistant.tenant_memberships_legacy_module_auth mm
--        ON mm.tenant_id = mt.id
--      LEFT JOIN invoiceassistant.users_legacy_module_auth mu ON mu.id = mm.user_id
--      LEFT JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
--      LEFT JOIN platform.tenant_memberships pm
--        ON pm.user_id = pu.id AND pm.status = 'ACTIVE'
--      WHERE pm.tenant_id IS NULL;
