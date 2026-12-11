-- V7: Fully-central auth re-key (CENTRAL_AUTH_PROGRESS.md Chunk 3, Option 2).
--
-- WebsiteAudit product-level auth is deleted (AuthController, module JWTs,
-- refresh tokens). The module TenantContext now carries CENTRAL tenant/user
-- UUIDs (populated by CentralProductContextFilter from the central
-- entitlement). Every websiteaudit table that references module tenant/user
-- ids is re-keyed module -> central via:
--   websiteaudit.tenant_memberships.tenant_id -> websiteaudit.users.email
--     -> platform.users.email -> platform.tenant_memberships (ACTIVE)
--     -> central tenant_id
--   websiteaudit.users.id -> websiteaudit.users.email
--     -> platform.users.email -> central user_id
-- Rows that cannot be mapped are NEVER dropped silently: they keep their
-- module ids, the FKs to the module identity tables are dropped (the FKs to
-- platform.tenants/platform.users are NOT created — cross-schema FKs would
-- couple schema lifecycles; integrity is app-level via the central context,
-- audited by the validation queries at the bottom).
--
-- Module identity tables (users, tenants, tenant_memberships) are ARCHIVED
-- (renamed *_legacy_module_auth), not dropped: audit_logs / notifications /
-- user_roles (inert scaffold tables, still FK'd into the archived tables)
-- and the password hashes stay available for migration auditing.
-- refresh_tokens is dropped: module refresh tokens are dead credentials
-- under fully-central auth (central FIXNA_SESSION only).
--
-- Tables re-keyed here:
--   website_audits        (tenant_id, created_by_user_id)
--   website_audit_checks  (tenant_id)
--   website_audit_jobs    (tenant_id, created_by_user_id)
--   website_audit_pages   (tenant_id)
--   ai_usage_logs         (tenant_id, user_id)
--
-- FK constraint names follow PostgreSQL's default <table>_<column>_fkey
-- (created inline in V1-V4). DROP ... IF EXISTS keeps the migration safe on
-- partially-applied databases.

-- 1. Drop dead module refresh tokens (entity deleted in Chunk 3).
DROP TABLE IF EXISTS websiteaudit.refresh_tokens;

-- 2. Build the deterministic module -> central mappings.
--    Multiple module tenants/memberships may converge on one central tenant;
--    DISTINCT ON keeps one deterministic mapping per module tenant, and the
--    same for module user -> central user (email match is unique on both
--    sides: websiteaudit.users.email UNIQUE, platform.users.email UNIQUE).
CREATE TEMP TABLE wa_central_tenant_map AS
SELECT DISTINCT ON (mt.id)
    mt.id AS module_tenant_id,
    pm.tenant_id AS central_tenant_id
FROM websiteaudit.tenants mt
JOIN websiteaudit.tenant_memberships mm ON mm.tenant_id = mt.id
JOIN websiteaudit.users mu ON mu.id = mm.user_id
JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
JOIN platform.tenant_memberships pm
  ON pm.user_id = pu.id AND pm.status = 'ACTIVE'
ORDER BY mt.id, pm.tenant_id;

CREATE TEMP TABLE wa_central_user_map AS
SELECT mu.id AS module_user_id, pu.id AS central_user_id
FROM websiteaudit.users mu
JOIN platform.users pu ON lower(pu.email) = lower(mu.email);

-- 3. Drop the FKs from domain tables into the module identity tables FIRST.
--    The re-key UPDATEs below write CENTRAL tenant/user ids, which are not
--    present in the module tenants/users tables; running them while the FKs
--    are still active fails with a foreign-key violation on any populated
--    database (it only passed on empty ones). No replacement constraints
--    are created (see NOTE below) -- integrity is app-level.
--    NOTE vs hospitality V6: a CHECK ... IN (SELECT ...) constraint is
--    illegal in PostgreSQL ("cannot use subquery in check constraint"), so
--    no replacement constraint is added here -- integrity for new rows is
--    app-level (ids come only from CentralProductContextFilter).
ALTER TABLE websiteaudit.website_audits
    DROP CONSTRAINT IF EXISTS website_audits_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS website_audits_created_by_user_id_fkey;
ALTER TABLE websiteaudit.website_audit_checks
    DROP CONSTRAINT IF EXISTS website_audit_checks_tenant_id_fkey;
ALTER TABLE websiteaudit.website_audit_jobs
    DROP CONSTRAINT IF EXISTS website_audit_jobs_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS website_audit_jobs_created_by_user_id_fkey;
ALTER TABLE websiteaudit.website_audit_pages
    DROP CONSTRAINT IF EXISTS website_audit_pages_tenant_id_fkey;
ALTER TABLE websiteaudit.ai_usage_logs
    DROP CONSTRAINT IF EXISTS ai_usage_logs_tenant_id_fkey,
    DROP CONSTRAINT IF EXISTS ai_usage_logs_user_id_fkey;

-- 4. Re-key domain tables (tenant_id first, then the user references).
UPDATE websiteaudit.website_audits wa
SET tenant_id = m.central_tenant_id
FROM wa_central_tenant_map m
WHERE wa.tenant_id = m.module_tenant_id;

UPDATE websiteaudit.website_audits wa
SET created_by_user_id = m.central_user_id
FROM wa_central_user_map m
WHERE wa.created_by_user_id = m.module_user_id;

UPDATE websiteaudit.website_audit_checks wc
SET tenant_id = m.central_tenant_id
FROM wa_central_tenant_map m
WHERE wc.tenant_id = m.module_tenant_id;

UPDATE websiteaudit.website_audit_jobs wj
SET tenant_id = m.central_tenant_id
FROM wa_central_tenant_map m
WHERE wj.tenant_id = m.module_tenant_id;

UPDATE websiteaudit.website_audit_jobs wj
SET created_by_user_id = m.central_user_id
FROM wa_central_user_map m
WHERE wj.created_by_user_id = m.module_user_id;

UPDATE websiteaudit.website_audit_pages wp
SET tenant_id = m.central_tenant_id
FROM wa_central_tenant_map m
WHERE wp.tenant_id = m.module_tenant_id;

UPDATE websiteaudit.ai_usage_logs au
SET tenant_id = m.central_tenant_id
FROM wa_central_tenant_map m
WHERE au.tenant_id = m.module_tenant_id;

UPDATE websiteaudit.ai_usage_logs au
SET user_id = m.central_user_id
FROM wa_central_user_map m
WHERE au.user_id = m.module_user_id;


-- 5. Archive module identity tables (never drop silently).
--    Order matters for FKs: memberships -> users/tenants, domain tables
--    (FKs dropped above), audit_logs/notifications -> tenants/users,
--    user_roles -> users/tenants (all follow the renames).
ALTER TABLE IF EXISTS websiteaudit.tenant_memberships RENAME TO tenant_memberships_legacy_module_auth;
ALTER TABLE IF EXISTS websiteaudit.users            RENAME TO users_legacy_module_auth;
ALTER TABLE IF EXISTS websiteaudit.tenants          RENAME TO tenants_legacy_module_auth;

COMMENT ON TABLE websiteaudit.users_legacy_module_auth IS
    'Archived in websiteaudit V7 (fully-central auth, Chunk 3). Module passwords are dead; identity lives in platform.users. Retained for migration audit; drop in a future cleanup migration.';
COMMENT ON TABLE websiteaudit.tenants_legacy_module_auth IS
    'Archived in websiteaudit V7 (fully-central auth, Chunk 3). Module tenant ids survive only as FK targets for unmappable audit/notification rows (see validation queries).';
COMMENT ON TABLE websiteaudit.tenant_memberships_legacy_module_auth IS
    'Archived in websiteaudit V7 (fully-central auth, Chunk 3). Authorization lives in platform.tenant_memberships + tenant entitlements.';

-- 6. Validation (run manually / in CI):
--    Domain rows still pointing at module tenants (unmappable leftovers):
--      SELECT 'website_audits' AS tbl, count(*) FROM websiteaudit.website_audits
--        WHERE tenant_id IN (SELECT id FROM websiteaudit.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'website_audit_checks', count(*) FROM websiteaudit.website_audit_checks
--        WHERE tenant_id IN (SELECT id FROM websiteaudit.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'website_audit_jobs', count(*) FROM websiteaudit.website_audit_jobs
--        WHERE tenant_id IN (SELECT id FROM websiteaudit.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'website_audit_pages', count(*) FROM websiteaudit.website_audit_pages
--        WHERE tenant_id IN (SELECT id FROM websiteaudit.tenants_legacy_module_auth)
--      UNION ALL
--      SELECT 'ai_usage_logs', count(*) FROM websiteaudit.ai_usage_logs
--        WHERE tenant_id IN (SELECT id FROM websiteaudit.tenants_legacy_module_auth);
--    Domain rows still pointing at module users (unmappable leftovers):
--      SELECT 'website_audits.created_by', count(*) FROM websiteaudit.website_audits
--        WHERE created_by_user_id IN (SELECT id FROM websiteaudit.users_legacy_module_auth)
--      UNION ALL
--      SELECT 'website_audit_jobs.created_by', count(*) FROM websiteaudit.website_audit_jobs
--        WHERE created_by_user_id IN (SELECT id FROM websiteaudit.users_legacy_module_auth)
--      UNION ALL
--      SELECT 'ai_usage_logs.user', count(*) FROM websiteaudit.ai_usage_logs
--        WHERE user_id IN (SELECT id FROM websiteaudit.users_legacy_module_auth);
--    Module users with NO central user (by email):
--      SELECT mu.id, mu.email FROM websiteaudit.users_legacy_module_auth mu
--      LEFT JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
--      WHERE pu.id IS NULL;
--    Module tenants with NO central mapping:
--      SELECT mt.id, mt.name FROM websiteaudit.tenants_legacy_module_auth mt
--      LEFT JOIN websiteaudit.tenant_memberships_legacy_module_auth mm
--        ON mm.tenant_id = mt.id
--      LEFT JOIN websiteaudit.users_legacy_module_auth mu ON mu.id = mm.user_id
--      LEFT JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
--      LEFT JOIN platform.tenant_memberships pm
--        ON pm.user_id = pu.id AND pm.status = 'ACTIVE'
--      WHERE pm.tenant_id IS NULL;
