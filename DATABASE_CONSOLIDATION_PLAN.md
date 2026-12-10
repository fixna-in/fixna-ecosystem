# Fixna Ecosystem — Database Consolidation Plan

## 1. Objective

Consolidate separate product databases into a single PostgreSQL database instance named **`platform_db`** accessed via a single application user **`platform_user`**, while maintaining strict tenant and product data isolation through **PostgreSQL schemas**.

---

## 2. Target Schema Topology

```text
platform_db
│
├── platform      # Shared identity (users, contact messages, corporate auth)
├── localboost    # LocalBoost business records, campaigns, analytics, SMB billing
├── consulting    # Consulting clients, engagements, proposals, invoicing, meetings
├── hospitality   # Hospitality stays, bookings, subscriptions
├── websiteaudit  # Website audit reports, jobs, crawl data
└── invoiceassistant # Invoice assistant extractions, documents, jobs, quotas
```

---

## 3. Migration Strategy

- **Per-Schema Flyway History**: A custom `FlywaySchemaStrategy` bean manages independent `flyway_schema_history` tables inside each of the six schemas.
- **No Version Collisions**: Because each schema maintains its own migration history, version numbers (e.g. `V1__...`) are scoped to their schema location and never collide.
- **Schema Ownership**: All database objects are owned by `fixna_user` (the Flyway/admin role), with least-privilege DML-only grants to the application role `platform_user` configured via `tools/platform/sql/create-platform-database.sql`. Per-schema grant migrations (platform V4, localboost V12, consulting V20, hospitality V5, websiteaudit V6, invoiceassistant V11) re-assert those grants on boot — see the 2026-12-10 `permission denied for table` (42501) incident: provisioning-time grants + default privileges only cover tables created afterwards *by `fixna_user`*.
- **DDL Execution**: Hibernate `ddl-auto` is set to `validate` in all environments; DDL modifications are strictly performed via ordered Flyway migrations.
