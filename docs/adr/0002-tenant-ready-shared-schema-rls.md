# ADR 0002: Tenant-Ready Shared Schema with RLS

Status: Accepted
Date: 2026-11-24

## Context

v1 serves one company, but the product is intended to become multi-client SaaS. A retrofit of tenancy later would be expensive and risky. Schema-per-tenant would multiply migration and operational complexity.

## Decision

Use a shared schema with `tenant_id` on every business table. Enforce tenant scoping in the application and PostgreSQL Row-Level Security as defense-in-depth. Keep `legal_entity_id` for statutory scope. Use a single tenant in v1.

## Consequences

- Future multi-client support does not require a schema rewrite.
- RLS and application tests are mandatory.
- Dedicated-database deployment can be offered later for enterprise clients.
- Cross-tenant analytics require explicit, audited aggregation paths.

## Alternatives Rejected

- Schema-per-tenant: migration and connection complexity.
- Database-per-tenant: too expensive for self-hosted v1.
- Add tenancy later: unacceptable security and migration risk.
