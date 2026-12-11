-- V13: Fully-central auth re-key (CENTRAL_AUTH_PROGRESS.md Chunk 5, Option 2).
-- LocalBoost product-level auth is deleted (AuthController/AuthService/module
-- JwtService/refresh tokens/session-exchange). The module TenantContext now
-- carries CENTRAL tenant/user UUIDs (populated by CentralProductContextFilter
-- from the central entitlement).
--
-- Mapping: localboost.tenant_memberships.tenant_id -> localboost.users.email
--   -> platform.users.email -> platform.tenant_memberships (ACTIVE)
--   -> central tenant_id;
-- localboost.users.id -> localboost.users.email -> platform.users.email
--   -> central user_id.
-- Unmappable rows KEEP their module ids (never dropped silently). Module
-- identity tables are ARCHIVED as *_legacy_module_auth (not dropped);
-- refresh_tokens is dropped as dead credentials. NO cross-schema FKs are
-- created (integrity is app-level via the central context).
--
-- Validation queries (expect 0 after a clean re-key; non-zero rows are
-- unmappable leftovers still carrying module ids):
--   SELECT count(*) FROM localboost.businesses b
--     LEFT JOIN platform.tenants t ON t.id = b.tenant_id WHERE t.id IS NULL;
--   (repeat per re-keyed table; join platform.users on user_id columns)

DROP TABLE IF EXISTS localboost.refresh_tokens;

CREATE TEMP TABLE lb_central_tenant_map AS
SELECT DISTINCT ON (mt.id)
    mt.id AS module_tenant_id,
    pm.tenant_id AS central_tenant_id
FROM localboost.tenants mt
JOIN localboost.tenant_memberships mm ON mm.tenant_id = mt.id
JOIN localboost.users mu ON mu.id = mm.user_id
JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
JOIN platform.tenant_memberships pm
  ON pm.user_id = pu.id AND pm.status = 'ACTIVE'
ORDER BY mt.id, pm.tenant_id;

CREATE TEMP TABLE lb_central_user_map AS
SELECT mu.id AS module_user_id, pu.id AS central_user_id
FROM localboost.users mu
JOIN platform.users pu ON lower(pu.email) = lower(mu.email);

-- Re-key domain tables
UPDATE localboost.businesses b SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE b.tenant_id = m.module_tenant_id;
UPDATE localboost.business_locations bl SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE bl.tenant_id = m.module_tenant_id;
UPDATE localboost.campaigns c SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE c.tenant_id = m.module_tenant_id;
UPDATE localboost.campaign_offers co SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE co.tenant_id = m.module_tenant_id;
UPDATE localboost.audiences a SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE a.tenant_id = m.module_tenant_id;
UPDATE localboost.geo_targets gt SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE gt.tenant_id = m.module_tenant_id;
UPDATE localboost.creatives cr SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE cr.tenant_id = m.module_tenant_id;
UPDATE localboost.campaign_channels cc SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE cc.tenant_id = m.module_tenant_id;
UPDATE localboost.platform_connections pc SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE pc.tenant_id = m.module_tenant_id;

UPDATE localboost.campaign_metrics cm SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE cm.tenant_id = m.module_tenant_id;
UPDATE localboost.leads l SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE l.tenant_id = m.module_tenant_id;
UPDATE localboost.ai_recommendations ar SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE ar.tenant_id = m.module_tenant_id;
UPDATE localboost.ai_usage au SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE au.tenant_id = m.module_tenant_id;
UPDATE localboost.ai_usage_log aul SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE aul.tenant_id = m.module_tenant_id;
UPDATE localboost.ai_usage_log aul SET user_id = m.central_user_id FROM lb_central_user_map m WHERE aul.user_id = m.module_user_id;
UPDATE localboost.subscriptions s SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE s.tenant_id = m.module_tenant_id;
UPDATE localboost.audit_logs al SET tenant_id = m.central_tenant_id FROM lb_central_tenant_map m WHERE al.tenant_id = m.module_tenant_id;
UPDATE localboost.audit_logs al SET user_id = m.central_user_id FROM lb_central_user_map m WHERE al.user_id = m.module_user_id;

-- Drop FKs into module identity tables
ALTER TABLE localboost.businesses DROP CONSTRAINT IF EXISTS businesses_tenant_id_fkey;
ALTER TABLE localboost.business_locations DROP CONSTRAINT IF EXISTS business_locations_tenant_id_fkey;
ALTER TABLE localboost.campaigns DROP CONSTRAINT IF EXISTS campaigns_tenant_id_fkey;
ALTER TABLE localboost.campaign_offers DROP CONSTRAINT IF EXISTS campaign_offers_tenant_id_fkey;
ALTER TABLE localboost.audiences DROP CONSTRAINT IF EXISTS audiences_tenant_id_fkey;
ALTER TABLE localboost.geo_targets DROP CONSTRAINT IF EXISTS geo_targets_tenant_id_fkey;
ALTER TABLE localboost.creatives DROP CONSTRAINT IF EXISTS creatives_tenant_id_fkey;
ALTER TABLE localboost.campaign_channels DROP CONSTRAINT IF EXISTS campaign_channels_tenant_id_fkey;
ALTER TABLE localboost.platform_connections DROP CONSTRAINT IF EXISTS platform_connections_tenant_id_fkey;
ALTER TABLE localboost.campaign_metrics DROP CONSTRAINT IF EXISTS campaign_metrics_tenant_id_fkey;
ALTER TABLE localboost.leads DROP CONSTRAINT IF EXISTS leads_tenant_id_fkey;
ALTER TABLE localboost.ai_recommendations DROP CONSTRAINT IF EXISTS ai_recommendations_tenant_id_fkey;
ALTER TABLE localboost.ai_usage DROP CONSTRAINT IF EXISTS ai_usage_tenant_id_fkey;
ALTER TABLE localboost.ai_usage_log DROP CONSTRAINT IF EXISTS ai_usage_log_tenant_id_fkey, DROP CONSTRAINT IF EXISTS ai_usage_log_user_id_fkey;
ALTER TABLE localboost.subscriptions DROP CONSTRAINT IF EXISTS subscriptions_tenant_id_fkey;
ALTER TABLE localboost.audit_logs DROP CONSTRAINT IF EXISTS audit_logs_tenant_id_fkey, DROP CONSTRAINT IF EXISTS audit_logs_user_id_fkey;

-- Archive module identity tables
ALTER TABLE IF EXISTS localboost.tenant_memberships RENAME TO tenant_memberships_legacy_module_auth;
ALTER TABLE IF EXISTS localboost.users RENAME TO users_legacy_module_auth;
ALTER TABLE IF EXISTS localboost.tenants RENAME TO tenants_legacy_module_auth;
