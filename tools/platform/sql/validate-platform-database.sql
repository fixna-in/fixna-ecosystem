-- =============================================================================
-- Fixna Unified Platform — Database validation queries (read-only).
-- Run after provisioning platform_db / before cutover. No destructive statements.
--   psql -v ON_ERROR_STOP=1 -f validate-platform-database.sql
-- =============================================================================

\echo '--- Schemas ---'
SELECT schema_name, schema_owner
FROM information_schema.schemata
WHERE schema_name IN ('platform','localboost','consulting','hospitality','websiteaudit','invoiceassistant')
ORDER BY schema_name;

\echo '--- Tables per schema (expect platform.users/contacts after Phase 2) ---'
SELECT table_schema, count(*) AS table_count
FROM information_schema.tables
WHERE table_schema IN ('platform','localboost','consulting','hospitality','websiteaudit','invoiceassistant')
  AND table_type = 'BASE TABLE'
GROUP BY table_schema
ORDER BY table_schema;

\echo '--- Flyway history per schema ---'
SELECT installed_rank, version, description, type, success
FROM platform.flyway_schema_history
ORDER BY installed_rank;

\echo '--- Privileges spot-check: platform_user DML-only on platform tables ---'
SELECT grantee, privilege_type
FROM information_schema.table_privileges
WHERE table_schema = 'platform' AND grantee = 'platform_user'
  AND privilege_type IN ('SELECT','INSERT','UPDATE','DELETE','TRUNCATE','REFERENCES','TRIGGER')
ORDER BY privilege_type;
-- Expected after provisioning: SELECT/INSERT/UPDATE/DELETE present;
-- TRUNCATE/REFERENCES/TRIGGER must NOT appear for platform_user.

\echo '--- DDL guard: platform_user must NOT hold CREATE on any product schema ---'
SELECT nspname AS schema, nspacl
FROM pg_namespace
WHERE nspname IN ('platform','localboost','consulting','hospitality','websiteaudit','invoiceassistant')
ORDER BY nspname;
-- Expected: fixna_user is schema owner (nspowner); platform_user appears only
-- with =U (USAGE), never =C (CREATE).

\echo '--- Schema owners (expect fixna_user everywhere) ---'
SELECT schema_name, schema_owner
FROM information_schema.schemata
WHERE schema_name IN ('platform','localboost','consulting','hospitality','websiteaudit','invoiceassistant')
ORDER BY schema_name;

\echo '--- Tenant-isolation spot-check (product schemas, when migrated) ---'
-- Each product schema must keep tenant_id on tenant-owned tables; example:
-- SELECT table_name FROM information_schema.columns
-- WHERE table_schema='localboost' AND column_name='tenant_id' ORDER BY table_name;

\echo '--- Extensions ---'
SELECT extname, extversion FROM pg_extension WHERE extname = 'pgcrypto';