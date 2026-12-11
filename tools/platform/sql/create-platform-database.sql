-- =============================================================================
-- Fixna Unified Platform — Database & User Initialization (CONSOLIDATED)
-- =============================================================================
-- Run this script ONCE (it is idempotent — safe to re-run) as a superuser
-- (e.g. postgres) on the VPS PostgreSQL instance:
--
--   psql -U postgres -v ON_ERROR_STOP=1 \
--     -v admin_password='<fixna_user password>' \
--     -v app_password='<platform_user password>' \
--     -f create-platform-database.sql
--
-- Role split (least privilege):
--   * fixna_user     — database + schema OWNER. Full manage/DDL rights.
--                      Used by Flyway (SPRING_FLYWAY_USER / SPRING_FLYWAY_PASSWORD)
--                      and by operators for manual DDL. NEVER used by the app
--                      datasource.
--   * platform_user  — application runtime user (Spring datasource).
--                      CONNECT + schema USAGE + SELECT/INSERT/UPDATE/DELETE
--                      on tables and sequences ONLY. No CREATE on schemas:
--                      any DDL issued by the app fails by design.
--
-- Schemas: platform (shared identity), localboost, consulting, hospitality,
-- websiteaudit, invoiceassistant — all owned by fixna_user.
--
-- Never commit real passwords; pass them via psql variables as shown above.
-- =============================================================================

\echo '--- Roles ---'

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'fixna_user') THEN
        EXECUTE format('CREATE ROLE fixna_user LOGIN PASSWORD %L', :'admin_password');
    ELSE
        -- Re-run keeps the role but refreshes the password from the variable.
        EXECUTE format('ALTER ROLE fixna_user WITH LOGIN PASSWORD %L', :'admin_password');
        RAISE NOTICE 'fixna_user already exists (password refreshed)';
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'platform_user') THEN
        EXECUTE format('CREATE ROLE platform_user LOGIN PASSWORD %L', :'app_password');
    ELSE
        EXECUTE format('ALTER ROLE platform_user WITH LOGIN PASSWORD %L', :'app_password');
        RAISE NOTICE 'platform_user already exists (password refreshed)';
    END IF;
END $$;

\echo '--- Database platform_db (owner: fixna_user) ---'

DO $$
BEGIN
    EXECUTE 'CREATE DATABASE platform_db OWNER fixna_user';
EXCEPTION WHEN duplicate_database THEN
    RAISE NOTICE 'platform_db already exists';
END $$;

-- Ensure ownership even on re-runs / pre-existing databases.
ALTER DATABASE platform_db OWNER TO fixna_user;
REVOKE ALL ON DATABASE platform_db FROM PUBLIC;
GRANT CONNECT, TEMPORARY ON DATABASE platform_db TO platform_user;

\c platform_db

CREATE EXTENSION IF NOT EXISTS pgcrypto;

\echo '--- Schemas (owner: fixna_user) ---'

CREATE SCHEMA IF NOT EXISTS platform AUTHORIZATION fixna_user;
CREATE SCHEMA IF NOT EXISTS localboost AUTHORIZATION fixna_user;
CREATE SCHEMA IF NOT EXISTS consulting AUTHORIZATION fixna_user;
CREATE SCHEMA IF NOT EXISTS hospitality AUTHORIZATION fixna_user;
CREATE SCHEMA IF NOT EXISTS websiteaudit AUTHORIZATION fixna_user;
CREATE SCHEMA IF NOT EXISTS invoiceassistant AUTHORIZATION fixna_user;

-- Ownership transfer on re-runs where a schema was previously created by
-- another role (e.g. platform_user from the early draft of this script).
ALTER SCHEMA platform OWNER TO fixna_user;
ALTER SCHEMA localboost OWNER TO fixna_user;
ALTER SCHEMA consulting OWNER TO fixna_user;
ALTER SCHEMA hospitality OWNER TO fixna_user;
ALTER SCHEMA websiteaudit OWNER TO fixna_user;
ALTER SCHEMA invoiceassistant OWNER TO fixna_user;

\echo '--- platform_user: DML-only grants (no CREATE / no DDL) ---'

-- USAGE lets the app resolve objects in the schemas; deliberately NO CREATE.
REVOKE CREATE ON SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant FROM platform_user;
GRANT USAGE ON SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant TO platform_user;

-- Existing tables/sequences (e.g. created by an earlier Flyway run):
-- read/write DML only — no TRUNCATE, REFERENCES, TRIGGER or ownership rights.
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant TO platform_user;
GRANT SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant TO platform_user;

REVOKE TRUNCATE, REFERENCES, TRIGGER ON ALL TABLES IN SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant FROM platform_user;

-- Future tables created by Flyway (running as fixna_user) automatically grant
-- DML to platform_user. FOR ROLE fixna_user is essential: default privileges
-- are bound to the role that CREATES the object, not the role altering them.
--
-- WARNING (2026-12-10 incident): this only works if Flyway connects as
-- fixna_user (SPRING_FLYWAY_USER) AND this script ran before any table was
-- created. If the app booted first, or Flyway ran as another creator role
-- (e.g. postgres), tables created afterwards have NO grants and the app fails
-- at runtime with "permission denied for table ..." (SQLState 42501) while
-- boot still succeeds. Re-running this script AFTER the first Flyway boot
-- repairs existing tables (lines 95-96); the per-schema grant migrations
-- (platform V4, localboost V12, consulting V20, hospitality V5,
-- websiteaudit V6, invoiceassistant V11) do the same automatically on boot.
-- For an already-broken database, run repair-platform-grants.sql instead.
ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO platform_user;
ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA platform, localboost, consulting, hospitality, websiteaudit, invoiceassistant
    GRANT SELECT, UPDATE ON SEQUENCES TO platform_user;

\echo 'platform_db initialization complete.'
\echo '  fixna_user    = owner / Flyway DDL user (SPRING_FLYWAY_USER + SPRING_FLYWAY_PASSWORD)'
\echo '  platform_user = app datasource user, read/write DML only (SPRING_DATASOURCE_USERNAME/PASSWORD)'
