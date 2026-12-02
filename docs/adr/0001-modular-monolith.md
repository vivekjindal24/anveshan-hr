# ADR 0001: Modular Monolith

Status: Accepted
Date: 2026-11-24

## Context

The HRMS must scale to 100k employees, remain operable by a small team, and support payroll and document workflows. A microservice architecture would add distributed transactions, deployment complexity, and operational burden before product-market fit.

## Decision

Use one Spring Boot codebase deployed as two profiles:

- `web`: API and BFF.
- `worker`: outbox, email, PDF, imports, payroll batch, schedules.

Modules are package boundaries enforced by ArchUnit. Cross-module access goes through service interfaces or domain events. The database is shared.

## Consequences

- Simpler deployment, testing, and transactions.
- Payroll and HR changes can be transactional.
- Scaling is vertical first, then worker replicas, then read replicas.
- Extraction to services requires an ADR and measured need.
- Module discipline is mandatory to avoid a tangled monolith.

## Alternatives Rejected

- Microservices: too much operational overhead for v1.
- Single shared service layer without modules: faster initially, but unsafe and hard to maintain.
