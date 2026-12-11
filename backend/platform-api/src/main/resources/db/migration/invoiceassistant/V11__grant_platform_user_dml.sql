-- V11: grant the application role (platform_user) DML on this schema's tables.
-- Mirrors websiteaudit/V6 (see that file for the permission-denied root cause).
-- No-op when platform_user does not exist (single-user local dev/Testcontainers).

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'platform_user') THEN
        GRANT USAGE ON SCHEMA invoiceassistant TO platform_user;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA invoiceassistant TO platform_user;
        GRANT SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA invoiceassistant TO platform_user;
        REVOKE TRUNCATE, REFERENCES, TRIGGER ON ALL TABLES IN SCHEMA invoiceassistant FROM platform_user;
        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA invoiceassistant
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO platform_user;
        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA invoiceassistant
            GRANT SELECT, UPDATE ON SEQUENCES TO platform_user;
        RAISE NOTICE 'platform_user DML grants ensured on schema invoiceassistant';
    ELSE
        RAISE NOTICE 'platform_user role not present; skipping DML grants (single-user mode)';
    END IF;
END $$;
