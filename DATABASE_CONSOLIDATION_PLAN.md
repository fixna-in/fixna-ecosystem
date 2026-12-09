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
- **Schema Ownership**: All database objects are owned by `platform_user` with least-privilege permissions configured via `tools/platform/sql/create-platform-database.sql`.
- **DDL Execution**: Hibernate `ddl-auto` is set to `validate` in all environments; DDL modifications are strictly performed via ordered Flyway migrations.
