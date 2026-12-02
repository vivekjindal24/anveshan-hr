# ADR 0006: Local Encrypted Object Storage

Status: Accepted
Date: 2026-11-24

## Context

Documents and payslips must be stored securely. MinIO is AGPL and adds a service; cloud object storage conflicts with the no-purchase/self-hosted constraint.

## Decision

Use an encrypted local volume behind a `FileStorage` interface. Store metadata in PostgreSQL and content under opaque keys. Add an S3-compatible adapter when scale or HA requires it. Prefer permissive-license alternatives after legal review.

## Consequences

- Simple v1 deployment.
- Backups must include file volumes.
- Single-server disk is a constraint; monitor capacity.
- Migration to S3-compatible storage later is isolated behind the interface.

## Alternatives Rejected

- MinIO: AGPL review and extra service.
- Cloud storage: purchase/network dependency.
- Database blobs: poor performance and backup size.
