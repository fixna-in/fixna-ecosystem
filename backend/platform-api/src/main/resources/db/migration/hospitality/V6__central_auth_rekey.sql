-- V6: Fully-central auth re-key (CENTRAL_AUTH_PROGRESS.md Chunk 2, Option 2).
--
-- Hospitality product-level auth is deleted (AuthController, module JWTs,
-- refresh tokens). Module TenantContexts now carry CENTRAL tenant/user UUIDs
-- (populated by CentralProductContextFilter from the central entitlement).
--
-- This migration re-keys the only hospitality table that references module
-- tenant ids -- subscriptions.tenant_id (shared billing entity validated at
-- startup) -- from module tenant -> central tenant via:
--   module tenant_memberships.tenant_id -> module users.email
--     -> platform.users.email -> platform.tenant_memberships (ACTIVE)
--     -> central tenant_id
-- Rows that cannot be mapped are NEVER dropped silently: they keep their
-- module tenant_id, the FK is re-pointed at the archived module tenants
-- table, and the validation query at the bottom lists them for follow-up.
--
-- Module identity tables (users, tenants, tenant_memberships) are ARCHIVED
-- (renamed *_legacy_module_auth), not dropped: audit_logs / notifications
-- (inert scaffold tables; hospitality has no domain endpoints yet) keep FKs
-- into the archived tables, and the password hashes stay available for
-- migration auditing. refresh_tokens is dropped: module refresh tokens are
-- dead credentials under fully-central auth (central FIXNA_SESSION only).

-- 1. Drop dead module refresh tokens (entity deleted in Chunk 2).
DROP TABLE IF EXISTS hospitality.refresh_tokens;

-- 2. Re-key subscriptions.tenant_id module -> central where mappable.
--    Multiple module memberships may converge on one central tenant; the
--    DISTINCT ON keeps one deterministic mapping per module tenant.
ALTER TABLE hospitality.subscriptions DROP CONSTRAINT IF EXISTS subscriptions_tenant_id_fkey;

WITH central_map AS (
    SELECT DISTINCT ON (mt.id)
        mt.id AS module_tenant_id,
        pm.tenant_id AS central_tenant_id
    FROM hospitality.tenants mt
    JOIN hospitality.tenant_memberships mm ON mm.tenant_id = mt.id
    JOIN hospitality.users mu ON mu.id = mm.user_id
    JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
    JOIN platform.tenant_memberships pm
      ON pm.user_id = pu.id AND pm.status = 'ACTIVE'
    ORDER BY mt.id, pm.tenant_id
),
rekeyed AS (
    UPDATE hospitality.subscriptions s
    SET tenant_id = cm.central_tenant_id
    FROM central_map cm
    WHERE s.tenant_id = cm.module_tenant_id
    RETURNING s.tenant_id
)
SELECT count(*) AS hospitality_v6_subscriptions_rekeyed FROM rekeyed;

-- 3. Archive module identity tables (never drop silently).
--    Order matters for FKs: memberships -> users/tenants, subscriptions ->
--    tenants, audit_logs/notifications -> tenants/users (all follow renames).
ALTER TABLE IF EXISTS hospitality.tenant_memberships RENAME TO tenant_memberships_legacy_module_auth;
ALTER TABLE IF EXISTS hospitality.users            RENAME TO users_legacy_module_auth;
ALTER TABLE IF EXISTS hospitality.tenants          RENAME TO tenants_legacy_module_auth;

-- 4. Re-point the subscriptions FK: mapped rows now reference central
--    platform.tenants; unmappable rows keep their module tenant id, which
--    still exists in the archived table. No single FK can span both, so the
--    FK is dropped and replaced by a CHECK that tenant_id exists in EITHER
--    set (app-level integrity for new rows; the validation query below is
--    the audit trail for unmappable leftovers).
ALTER TABLE hospitality.subscriptions
    ADD CONSTRAINT ck_subscriptions_tenant_known CHECK (
        tenant_id IN (SELECT id FROM hospitality.tenants_legacy_module_auth)
        OR tenant_id IN (SELECT id FROM platform.tenants)
    );

COMMENT ON TABLE hospitality.users_legacy_module_auth IS
    'Archived in hospitality V6 (fully-central auth, Chunk 2). Module passwords are dead; identity lives in platform.users. Retained for migration audit; drop in a future cleanup migration.';
COMMENT ON TABLE hospitality.tenants_legacy_module_auth IS
    'Archived in hospitality V6 (fully-central auth, Chunk 2). Module tenant ids survive only as FK targets for unmappable subscriptions/audit rows (see validation query).';
COMMENT ON TABLE hospitality.tenant_memberships_legacy_module_auth IS
    'Archived in hospitality V6 (fully-central auth, Chunk 2). Authorization lives in platform.tenant_memberships + tenant_membership_roles.';

-- 5. Validation (run manually / in CI):
--    Unmappable subscriptions still pointing at module tenants:
--      SELECT s.id, s.tenant_id, s.plan_code, s.status
--      FROM hospitality.subscriptions s
--      JOIN hospitality.tenants_legacy_module_auth t ON t.id = s.tenant_id;
--    Module users with NO central user (by email):
--      SELECT mu.id, mu.email FROM hospitality.users_legacy_module_auth mu
--      LEFT JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
--      WHERE pu.id IS NULL;
