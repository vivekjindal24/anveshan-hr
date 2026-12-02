# ADR 0005: Transactional Outbox and Spring Batch

Status: Accepted
Date: 2026-11-24

## Context

Email, PDF generation, imports, notifications, and payroll processing must survive restarts and avoid dual-write inconsistency. Kafka/Redis would add infrastructure before scale requires it.

## Decision

- Use a PostgreSQL transactional outbox for async events.
- Use a worker profile to poll with `FOR UPDATE SKIP LOCKED`, retry, and dead-letter.
- Use Spring Batch for payroll and large imports with chunking, checkpoint/restart, and idempotent run keys.
- Use ShedLock when multiple workers are introduced.

## Consequences

- Durable async without extra infrastructure.
- At-least-once delivery; consumers must be idempotent.
- Outbox lag and dead letters must be monitored.
- Payroll jobs are resumable and auditable.

## Alternatives Rejected

- Kafka: operational overhead for v1.
- Redis queue: durability and licensing considerations; not needed yet.
- In-process async: loses work on restart.
