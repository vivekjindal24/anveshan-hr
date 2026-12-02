# Architecture

Status: Approved v1.0
Date: 2026-11-24

## 1. Architecture Principles

- Modular monolith first; extract services only when a measured boundary requires it.
- PostgreSQL is the source of truth.
- Tenant isolation is enforced at the application and database layers.
- Every sensitive action is authorized, validated, idempotent where needed, and audited.
- Async work is durable through a transactional outbox and Spring Batch.
- Prefer boring, supported, open-source components with acceptable licenses.
- Keep the smallest complete change; do not add infrastructure without a demonstrated need.
- Never cut security, validation, accessibility, or statutory correctness for speed.

## 2. System Context

```text
Browser
  |
  v
Caddy (TLS, security headers, static frontend, reverse proxy)
  |
  +--> Spring Boot BFF/API (web profile)
  |       |
  |       +--> PostgreSQL 17 (tenant data, RLS, audit, outbox)
  |       +--> Keycloak (OIDC identity)
  |       +--> File storage (encrypted local volume)
  |       +--> SMTP (Postfix)
  |
  +--> Spring Boot worker (worker profile)
          |
          +--> PostgreSQL (jobs, outbox)
          +--> File storage
          +--> SMTP
```

## 3. Runtime Topology

### Edge

- Caddy terminates TLS.
- Serves the built React SPA.
- Proxies `/api`, `/oauth2`, `/login`, and `/logout` to the Spring BFF.
- Adds security headers, request IDs, rate limits, and access logs.
- Only 80/443 and required mail ports are exposed.

### Application

- One Spring Boot codebase, two runtime profiles:
  - `web`: HTTP API, BFF session, authorization, synchronous commands/queries.
  - `worker`: outbox, email, PDF generation, imports, payroll batch, scheduled jobs.
- Spring Session JDBC for BFF sessions; no Redis requirement.
- Caffeine for bounded in-process caching.
- ShedLock for scheduled job coordination when HA is introduced.
- Bucket4j for application-level rate limiting.

### Data

- PostgreSQL 17.
- Flyway forward-only migrations.
- PostgreSQL RLS as defense-in-depth.
- Encrypted local file volume for documents; S3-compatible adapter later.
- pgBackRest for PITR; restic for file backups.

### Identity

- Keycloak realm per deployment initially; one realm `hrms`.
- Tenant claim mapper from user attribute.
- Coarse roles in Keycloak; fine-grained permissions and data scopes in the application.
- MFA required for privileged roles; step-up for payroll release and termination.
- Spring BFF uses authorization-code flow; browser never holds access/refresh tokens.

## 4. Module Boundaries

| Module | Responsibility |
| --- | --- |
| `platform` | Tenant context, errors, audit, outbox, idempotency, time, money, encryption |
| `identity` | User linkage, roles, permissions, session profile, MFA policy hooks |
| `tenant` | Tenant, legal entity, locations, configuration |
| `org` | Org units, job family/profile, positions, grades, cost centers |
| `people` | Person, employment, job assignment, compensation, statutory profile |
| `documents` | Templates, PDF generation, file storage, e-sign, verification |
| `workflow` | Workflow definitions, approval tasks, delegation, escalation |
| `leave` | Leave policies, accrual, ledger, requests, balances |
| `attendance` | Shifts, rosters, punches, imports, regularization, close |
| `payroll` | Salary structures, inputs, runs, payslips, statutory engine, returns |
| `offboarding` | Exit cases, clearance, settlement, letters, access revocation |
| `notifications` | In-app notifications, email outbox, preferences |
| `reporting` | Read models, exports, scheduled reports |
| `audit` | Append-only audit queries and evidence |
| `integration` | Bank, accounting, biometric, email, SSO adapters |
| `ai` | Local assistive provider, guardrails, interaction audit |

Enforce boundaries with ArchUnit. Cross-module calls go through explicit service interfaces or domain events, never repository leakage.

## 5. Tenancy Model

```text
tenant
  └── legal_entity
        └── location
              └── org_unit hierarchy
                    └── position
                          └── employment
                                └── person
```

- `tenant_id` is present on every business table.
- `legal_entity_id` is present where statutory or payroll scope requires it.
- Tenant context comes from the authenticated session/claim, never request body or query parameter.
- Application queries are tenant-scoped; PostgreSQL RLS is the backstop.
- Cross-tenant access returns 404 to avoid enumeration.
- v1 seeds one tenant and one legal entity.
- Future multi-client SaaS uses shared schema + RLS; dedicated database is an enterprise option later.

## 6. Data Rules

- Internal keys are bigint; externally exposed aggregates use public UUIDs.
- Use `timestamptz` or UTC timestamps; display in Asia/Kolkata.
- Use `numeric(14,2)` for money; never floating point.
- Effective-dated records use `effective_from`, `effective_to`, `recorded_at`, and `supersedes_id`.
- Core HR, payroll, and statutory fields are typed columns, not generic JSON.
- JSON is allowed only for optional metadata, rule parameters, and integration payloads.
- Soft delete is not used for statutory records; use status, effective end dates, and retention.
- All mutable aggregates carry an optimistic-lock `version`.

## 7. Authorization

Two layers:

1. Coarse authentication and role claims from Keycloak.
2. Fine-grained application permission checks:
   - resource: employee, document, leave, attendance, payroll, report, admin
   - action: read, create, update, approve, release, export, delete
   - scope: self, team, department, legal entity, tenant
   - field-level access: salary, bank, statutory IDs, tax, medical, confidential cases

Rules:

- Server is authoritative; frontend hiding is only UX.
- Separation of duties: payroll prepare, approve, and release are distinct permissions.
- Break-glass super-admin access is time-boxed and audited.
- Sensitive reads are audited.
- No generic CRUD for employee, payroll, document, leave, attendance, or offboarding domains.

## 8. Async and Jobs

- Transactional outbox table written in the same transaction as the domain change.
- Worker polls with `FOR UPDATE SKIP LOCKED`, retries with backoff, and dead-letters.
- Email, PDF, notifications, exports, imports, and webhooks use outbox jobs.
- Payroll uses Spring Batch with chunking, checkpoint/restart, and idempotent run keys.
- Scheduled jobs: leave accrual, year-end close, compliance reminders, document expiry, backup verification.
- No distributed transaction across modules; use domain events and reconciliation.

## 9. Documents and E-sign

- HTML/CSS templates rendered to PDF with a license-reviewed library.
- Template versions are immutable after use.
- Generated document stores hash, template version, merge data snapshot, and audit.
- File storage abstraction: local encrypted volume now; S3-compatible later.
- ClamAV scans document bytes before encrypted storage; malware and scanner outages fail closed. Short-lived signed downloads.
- Internal e-sign: recipient, consent, OTP, IP, user agent, timestamp, document hash, audit events.
- Public verification uses an opaque token and shows minimal data.
- Aadhaar eSign/DSC is out of scope until a licensed provider and legal review exist.

## 10. Email

- `EmailSender` interface with an SMTP implementation.
- Outbox worker sends; status, retries, bounce, suppression, and audit are stored.
- Thymeleaf templates; attachments generated by documents module.
- Postfix + OpenDKIM + SPF/DMARC/PTR.
- Mailpit in development.
- Provider abstraction allows an existing SMTP relay without code changes.

## 11. AI

- Local provider only; no external LLM calls.
- Capabilities: policy Q&A, leave assistant, payroll explainer, onboarding checklist, helpdesk triage, analytics narration, navigation.
- Guardrails: PII redaction, prompt/output audit, capability allowlist, rate limits, no irreversible action without explicit human confirmation.
- AI never calculates payroll, approves leave, terminates employment, or changes compensation.

## 12. Frontend

- React 19, Vite, TypeScript.
- Same-origin BFF; no tokens in localStorage/sessionStorage.
- TanStack Query for server state; React Hook Form + Zod for complex forms.
- Feature-based structure; shared design primitives; no heavy UI kit.
- Route-level code splitting; role-aware navigation; server permissions authoritative.
- WCAG 2.1 AA; responsive ESS/MSS; `en-IN` formatting.
- OpenAPI-generated TypeScript types; Playwright E2E.

## 13. Deployment

- Docker Compose on Ubuntu 24.04.
- Edge: Caddy.
- Internal services: app, worker, PostgreSQL, Keycloak, Postfix, backup.
- Optional observability: Prometheus, Grafana/Loki or Apache-2.0 alternatives after license review.
- Secrets via Docker secrets; no secrets in images or repo.
- Staging compose project with separate database and credentials.
- Backups before migrations; rollback image and forward-fix migration strategy.

## 14. Observability

- Structured JSON logs with request ID, tenant ID, actor ID, trace ID.
- Metrics: HTTP latency/error rate, DB connections, outbox lag, job failures, mail failures, disk, certificate expiry.
- Traces for API and worker jobs.
- Alerts for payroll failures, backup failures, mail failures, high error rate, and disk pressure.
- Audit log is separate from application logs and append-only.

## 15. License Guardrails

Preferred: MIT, Apache-2.0, BSD, PostgreSQL License.

Review required: LGPL libraries used as unmodified dependencies; AGPL services in the SaaS path. Avoid hard dependencies on iText, MinIO, Documenso, and AGPL Grafana until legal review. PostgreSQL/outbox and local storage are the default to minimize license and operational risk.

## 16. Related ADRs

- `adr/0001-modular-monolith.md`
- `adr/0002-tenant-ready-shared-schema-rls.md`
- `adr/0003-keycloak-bff.md`
- `adr/0004-postgresql-flyway.md`
- `adr/0005-outbox-spring-batch.md`
- `adr/0006-local-object-storage.md`
