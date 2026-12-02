# ADR 0004: PostgreSQL 17 with Flyway

Status: Accepted
Date: 2026-11-24

## Context

The current H2 file database with `ddl-auto: update` cannot support concurrency, RLS, reliable migrations, payroll scale, or production operations.

## Decision

Use PostgreSQL 17 as the source of truth and Flyway for forward-only migrations. Use Testcontainers PostgreSQL for integration tests. Hibernate validates the schema; it never creates it.

## Consequences

- Reliable migrations and rollback/restore planning.
- RLS and advanced indexing available.
- Operational backup/PITR required.
- Developers need Docker/PostgreSQL for integration tests.
- Schema changes require migration review.

## Alternatives Rejected

- H2: not production-grade for this scope.
- MySQL: viable but weaker RLS/fit for this design.
- Hibernate auto-DDL: unsafe and non-deterministic.
