-- V6: grant the application role (platform_user) DML on this schema's tables.
--
-- Root cause of the 2026-12-10 website-audit worker failure
-- ("ERROR: permission denied for table website_audit_jobs", SQLState 42501):
-- tools/platform/sql/create-platform-database.sql only grants DML on tables
-- that exist when it runs; tables created afterwards rely on
-- ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user matching the role Flyway
-- actually connected as. When the database was provisioned before the first
-- Flyway boot (or Flyway ran as another creator role, e.g. postgres), that
-- match silently missed and platform_user could not UPDATE the tables it
-- reads — the scheduled requeueExpired() tick failed every poll.
--
-- This migration repairs the existing tables and re-asserts the default
-- privileges for future tables created by the Flyway owner. It is a no-op
-- when platform_user does not exist (single-user local dev / Testcontainers,
-- where the tables are owned by the connecting user and need no grants).
-- Platform-api only — never copy into the standalone product services.

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'platform_user') THEN
        GRANT USAGE ON SCHEMA websiteaudit TO platform_user;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA websiteaudit TO platform_user;
        GRANT SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA websiteaudit TO platform_user;
        -- Least privilege: undo any over-broad grant; the app never truncates.
        REVOKE TRUNCATE, REFERENCES, TRIGGER ON ALL TABLES IN SCHEMA websiteaudit FROM platform_user;
        -- Future tables created by the Flyway owner (fixna_user in prod)
        -- automatically grant DML to platform_user.
        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA websiteaudit
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO platform_user;
        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA websiteaudit
            GRANT SELECT, UPDATE ON SEQUENCES TO platform_user;
        RAISE NOTICE 'platform_user DML grants ensured on schema websiteaudit';
    ELSE
        RAISE NOTICE 'platform_user role not present; skipping DML grants (single-user mode)';
    END IF;
END $$;
