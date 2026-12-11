-- V21: Fully-central auth re-key (CENTRAL_AUTH_PROGRESS.md Chunk 6, Option 2).
-- Consulting STAFF product-level auth is deleted (AuthController/AuthService/
-- session-exchange; staff tenant-token branch). Staff login is central only
-- (/api/v1/platform/auth/**, FIXNA_SESSION cookie); the module TenantContext
-- now carries CENTRAL tenant/user UUIDs (CentralProductContextFilter).
--
-- PORTAL EXCEPTION (deliberate, Chunk 7): the client-portal token flow
-- (PortalAuthService/PortalAuthController, consulting JwtService) still
-- mints clientId-scoped tokens, so consulting.refresh_tokens is KEPT here
-- (staff rows are dead credentials but schema-parity until Chunk 7) and
-- re-keyed module->central below instead of dropped. Chunk 7 retires it.
--
-- Mapping: consulting.tenant_memberships.tenant_id -> consulting.users.email
--   -> platform.users.email -> platform.tenant_memberships (ACTIVE)
--   -> central tenant_id; consulting.users.id -> consulting.users.email
--   -> platform.users.email -> central user_id (same mapping as V13 localboost).
-- Unmappable rows KEEP their module ids (never dropped silently). Module
-- identity tables are ARCHIVED as *_legacy_module_auth (not dropped).
-- NO cross-schema FKs are created (integrity is app-level via the central
-- context).
--
-- Validation queries (expect 0 after a clean re-key; non-zero rows are
-- unmappable leftovers still carrying module ids):
--   SELECT count(*) FROM consulting.clients c
--     LEFT JOIN platform.tenants t ON t.id = c.tenant_id WHERE t.id IS NULL;
--   (repeat per re-keyed table; join platform.users on user_id columns)

CREATE TEMP TABLE cs_central_tenant_map AS
SELECT DISTINCT ON (mt.id)
    mt.id AS module_tenant_id,
    pm.tenant_id AS central_tenant_id
FROM consulting.tenants mt
JOIN consulting.tenant_memberships mm ON mm.tenant_id = mt.id
JOIN consulting.users mu ON mu.id = mm.user_id
JOIN platform.users pu ON lower(pu.email) = lower(mu.email)
JOIN platform.tenant_memberships pm
  ON pm.user_id = pu.id AND pm.status = 'ACTIVE'
ORDER BY mt.id, pm.tenant_id;

CREATE TEMP TABLE cs_central_user_map AS
SELECT mu.id AS module_user_id, pu.id AS central_user_id
FROM consulting.users mu
JOIN platform.users pu ON lower(pu.email) = lower(mu.email);

-- Re-key domain tables (tenant_id)
UPDATE consulting.clients c SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE c.tenant_id = m.module_tenant_id;
UPDATE consulting.client_contacts cc SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE cc.tenant_id = m.module_tenant_id;
UPDATE consulting.consulting_profiles cp SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE cp.tenant_id = m.module_tenant_id;
UPDATE consulting.consulting_services cs SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE cs.tenant_id = m.module_tenant_id;
UPDATE consulting.engagements e SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE e.tenant_id = m.module_tenant_id;
UPDATE consulting.projects p SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE p.tenant_id = m.module_tenant_id;
UPDATE consulting.milestones ms SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE ms.tenant_id = m.module_tenant_id;
UPDATE consulting.tasks t SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE t.tenant_id = m.module_tenant_id;
UPDATE consulting.meetings mt SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE mt.tenant_id = m.module_tenant_id;
UPDATE consulting.proposals p SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE p.tenant_id = m.module_tenant_id;
UPDATE consulting.proposal_items pi SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE pi.tenant_id = m.module_tenant_id;
UPDATE consulting.invoices i SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE i.tenant_id = m.module_tenant_id;
UPDATE consulting.invoice_lines il SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE il.tenant_id = m.module_tenant_id;
UPDATE consulting.payments p SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE p.tenant_id = m.module_tenant_id;
UPDATE consulting.testimonials t SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE t.tenant_id = m.module_tenant_id;
UPDATE consulting.ai_usage_logs aul SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE aul.tenant_id = m.module_tenant_id;
UPDATE consulting.tenant_quotas tq SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE tq.tenant_id = m.module_tenant_id;
UPDATE consulting.subscriptions s SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE s.tenant_id = m.module_tenant_id;
UPDATE consulting.audit_logs al SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE al.tenant_id = m.module_tenant_id;
UPDATE consulting.notifications n SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE n.tenant_id = m.module_tenant_id;

-- Re-key user reference columns
UPDATE consulting.audit_logs al SET user_id = m.central_user_id FROM cs_central_user_map m WHERE al.user_id = m.module_user_id;
UPDATE consulting.notifications n SET user_id = m.central_user_id FROM cs_central_user_map m WHERE n.user_id = m.module_user_id;
UPDATE consulting.client_portal_memberships cpm SET user_id = m.central_user_id FROM cs_central_user_map m WHERE cpm.user_id = m.module_user_id;
UPDATE consulting.meetings mt SET organizer_user_id = m.central_user_id FROM cs_central_user_map m WHERE mt.organizer_user_id = m.module_user_id;
UPDATE consulting.payments p SET recorded_by_user_id = m.central_user_id FROM cs_central_user_map m WHERE p.recorded_by_user_id = m.module_user_id;
UPDATE consulting.ai_usage_logs aul SET user_id = m.central_user_id FROM cs_central_user_map m WHERE aul.user_id = m.module_user_id;
UPDATE consulting.refresh_tokens rt SET user_id = m.central_user_id FROM cs_central_user_map m WHERE rt.user_id = m.module_user_id;

-- Drop FKs into module identity tables (tenants/users). Intra-schema FKs
-- between domain tables (clients, projects, invoices, ...) are kept.
ALTER TABLE consulting.clients DROP CONSTRAINT IF EXISTS clients_tenant_id_fkey;
ALTER TABLE consulting.client_contacts DROP CONSTRAINT IF EXISTS client_contacts_tenant_id_fkey;
ALTER TABLE consulting.consulting_profiles DROP CONSTRAINT IF EXISTS consulting_profiles_tenant_id_fkey;
ALTER TABLE consulting.consulting_services DROP CONSTRAINT IF EXISTS consulting_services_tenant_id_fkey;
ALTER TABLE consulting.engagements DROP CONSTRAINT IF EXISTS engagements_tenant_id_fkey;
ALTER TABLE consulting.projects DROP CONSTRAINT IF EXISTS projects_tenant_id_fkey;
ALTER TABLE consulting.milestones DROP CONSTRAINT IF EXISTS milestones_tenant_id_fkey;
ALTER TABLE consulting.tasks DROP CONSTRAINT IF EXISTS tasks_tenant_id_fkey;
ALTER TABLE consulting.meetings DROP CONSTRAINT IF EXISTS meetings_tenant_id_fkey, DROP CONSTRAINT IF EXISTS meetings_organizer_user_id_fkey;
ALTER TABLE consulting.proposals DROP CONSTRAINT IF EXISTS proposals_tenant_id_fkey;
ALTER TABLE consulting.proposal_items DROP CONSTRAINT IF EXISTS proposal_items_tenant_id_fkey;
ALTER TABLE consulting.invoices DROP CONSTRAINT IF EXISTS invoices_tenant_id_fkey;
ALTER TABLE consulting.invoice_lines DROP CONSTRAINT IF EXISTS invoice_lines_tenant_id_fkey;
ALTER TABLE consulting.payments DROP CONSTRAINT IF EXISTS payments_tenant_id_fkey, DROP CONSTRAINT IF EXISTS payments_recorded_by_user_id_fkey;
ALTER TABLE consulting.testimonials DROP CONSTRAINT IF EXISTS testimonials_tenant_id_fkey;
ALTER TABLE consulting.ai_usage_logs DROP CONSTRAINT IF EXISTS ai_usage_logs_tenant_id_fkey;
ALTER TABLE consulting.tenant_quotas DROP CONSTRAINT IF EXISTS tenant_quotas_tenant_id_fkey;
ALTER TABLE consulting.subscriptions DROP CONSTRAINT IF EXISTS subscriptions_tenant_id_fkey;
ALTER TABLE consulting.audit_logs DROP CONSTRAINT IF EXISTS audit_logs_tenant_id_fkey, DROP CONSTRAINT IF EXISTS audit_logs_user_id_fkey;
ALTER TABLE consulting.notifications DROP CONSTRAINT IF EXISTS notifications_tenant_id_fkey, DROP CONSTRAINT IF EXISTS notifications_user_id_fkey;
ALTER TABLE consulting.client_portal_memberships DROP CONSTRAINT IF EXISTS client_portal_memberships_tenant_id_fkey, DROP CONSTRAINT IF EXISTS client_portal_memberships_user_id_fkey;
ALTER TABLE consulting.refresh_tokens DROP CONSTRAINT IF EXISTS refresh_tokens_tenant_id_fkey, DROP CONSTRAINT IF EXISTS refresh_tokens_user_id_fkey;

-- Archive module identity tables (kept for audit; never dropped silently).
-- refresh_tokens.archived in Chunk 7 once the portal flow is central.
ALTER TABLE IF EXISTS consulting.tenant_memberships RENAME TO tenant_memberships_legacy_module_auth;
ALTER TABLE IF EXISTS consulting.users RENAME TO users_legacy_module_auth;
ALTER TABLE IF EXISTS consulting.tenants RENAME TO tenants_legacy_module_auth;

UPDATE consulting.client_portal_memberships cpm SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE cpm.tenant_id = m.module_tenant_id;
UPDATE consulting.refresh_tokens rt SET tenant_id = m.central_tenant_id FROM cs_central_tenant_map m WHERE rt.tenant_id = m.module_tenant_id;
