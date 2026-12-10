-- =============================================================================
-- Fixna Unified Platform — repair platform_user DML grants (idempotent)
-- =============================================================================
-- Symptom repaired (2026-12-10): the website-audit worker fails every tick with
--   ERROR: permission denied for table website_audit_jobs   (SQLState 42501)
-- on UPDATE websiteaudit.website_audit_jobs ... (jobs.requeueExpired).
-- Cause: platform_user had schema USAGE but no table grants. The provisioning
-- script (create-platform-database.sql) only grants on tables that exist when
-- it runs; later tables depend on ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user
-- matching the role Flyway actually created them as. If provisioning ran
-- before the first boot, or Flyway ran as a different creator (postgres),
-- every table created afterwards is missing grants — in ALL six schemas, not
-- just websiteaudit.
--
-- Run as the platform_db owner (fixna_user) or a superuser, ONCE, then restart
-- / redeploy platform-api (the patched image also runs per-schema grant
-- migrations, so this script is the immediate, no-redeploy repair):
--   psql -U fixna_user -d platform_db -v ON_ERROR_STOP=1 \
--     -f tools/platform/sql/repair-platform-grants.sql
-- Safe to re-run. Grants DML only (SELECT/INSERT/UPDATE/DELETE + sequence
-- SELECT/UPDATE); TRUNCATE/REFERENCES/TRIGGER are revoked, schema CREATE is
-- never granted — platform_user stays unable to run DDL by design.
-- =============================================================================

\echo '--- platform_user: repair DML grants on all product schemas ---'

-- The six product schemas are created by create-platform-database.sql. Guard
-- each statement so this repair also runs on a partially provisioned database
-- (e.g. only websiteaudit exists yet) instead of aborting on the first
-- missing schema. GRANT ... ON ALL TABLES in a missing schema errors, hence
-- the per-schema existence check.
DO $$
DECLARE
    s text;
    schemas text[] := ARRAY['platform','localboost','consulting','hospitality','websiteaudit','invoiceassistant'];
BEGIN
    FOREACH s IN ARRAY schemas LOOP
        IF EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = s) THEN
            EXECUTE format('GRANT USAGE ON SCHEMA %I TO platform_user', s);
            EXECUTE format('REVOKE CREATE ON SCHEMA %I FROM platform_user', s);
            EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA %I TO platform_user', s);
            EXECUTE format('GRANT SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA %I TO platform_user', s);
            EXECUTE format('REVOKE TRUNCATE, REFERENCES, TRIGGER ON ALL TABLES IN SCHEMA %I FROM platform_user', s);
            RAISE NOTICE 'platform_user DML ensured on schema %', s;
        ELSE
            RAISE WARNING 'schema % missing; skipping (run create-platform-database.sql first)', s;
        END IF;
    END LOOP;
END $$;

-- Future tables: re-assert default privileges for the Flyway creator role.
-- (If Flyway has been connecting as a role other than fixna_user, also set
--  SPRING_FLYWAY_USER=fixna_user in Dokploy and re-run this script.)
-- ALTER DEFAULT PRIVILEGES ... IN SCHEMA errors on a missing schema, so this
-- stays a plain statement: on a correctly provisioned platform_db all six
-- schemas exist. Guarded by ON_ERROR_STOP=0 in docs for partial databases.
ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO platform_user;
ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant
    GRANT SELECT, UPDATE ON SEQUENCES TO platform_user;

\echo '--- Verify: tables where platform_user lacks UPDATE (expect 0 rows) ---'
SELECT n.nspname AS schema, c.relname AS table_name
FROM pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE c.relkind = 'r'
  AND n.nspname IN ('platform','localboost','consulting','hospitality','websiteaudit','invoiceassistant')
  AND NOT has_table_privilege('platform_user', c.oid, 'UPDATE')
ORDER BY n.nspname, c.relname;

\echo 'platform_user grant repair complete.'
