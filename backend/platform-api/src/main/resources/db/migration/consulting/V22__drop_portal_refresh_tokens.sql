-- V22: Retire the consulting client-portal refresh-token table
-- (CENTRAL_AUTH_PROGRESS.md Chunk 7, Option 2).
--
-- Chunk 6 kept consulting.refresh_tokens (re-keyed module->central) because
-- the portal token flow still minted clientId-scoped consulting JWTs. Chunk 7
-- makes the portal fully central: the FIXNA_SESSION cookie is the only
-- credential, CentralProductContextFilter resolves the ClientPortalMembership
-- scope per request, and the portal login/refresh endpoints + consulting
-- JwtService/RefreshToken stack are deleted. The refresh_tokens rows are
-- therefore dead credentials: this migration DROPS the table (documented
-- here, never silently) instead of archiving it, because hashed bearer
-- credentials must not be retained. The module identity tables archived by
-- V21 (*_legacy_module_auth) are untouched; no other consulting table
-- referenced refresh_tokens. NO cross-schema FKs are created.
--
-- Validation query (expect NULL / table absent after this migration):
--   SELECT to_regclass('consulting.refresh_tokens');

DROP TABLE IF EXISTS consulting.refresh_tokens;