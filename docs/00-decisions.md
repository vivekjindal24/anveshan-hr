# Decision Log

Status: Approved v1.0
Date: 2026-11-24

## Locked Decisions

| ID | Decision | Rationale | Consequence |
| --- | --- | --- | --- |
| D-001 | India-only v1 | Statutory and payroll scope must be correct before global expansion | INR, IST, April-March FY, Indian statutory rule sets |
| D-002 | One company now, tenant-ready architecture | Startup use now, multi-client Workday-like product later | `tenant_id` and RLS from day one; no SaaS billing in v1 |
| D-003 | One legal entity initially | Startup structure; avoid premature multi-entity complexity | Schema supports multiple legal entities; UI starts with one |
| D-004 | 100k employee records, 5k concurrent sessions | Lakh-scale target | Batch payroll, indexes, partitioning plan, load tests |
| D-005 | Single self-hosted server first | No purchases; fastest secure v1 | Docker Compose, encrypted volumes, backups, later HA |
| D-006 | Java 21 target, current Spring Boot 3.x | Secure, supported runtime | Incremental migration; no feature changes during upgrade |
| D-007 | PostgreSQL 17 + Flyway | Reliable relational core, migrations, RLS | Remove H2 from runtime; Testcontainers for tests |
| D-008 | Keycloak + Spring BFF | Avoid building identity; no browser tokens | OIDC, MFA, session cookie, CSRF, step-up auth |
| D-009 | In-house India payroll | Full control, no vendor dependency | CA validation, golden tests, parallel payroll runs |
| D-010 | Modular monolith with web and worker profiles | Smallest complete architecture for scale | No microservices, Kafka, or distributed transactions in v1 |
| D-011 | PostgreSQL transactional outbox + Spring Batch | Durable async without extra infrastructure | No Redis/Kafka in v1; add Valkey only if needed |
| D-012 | Encrypted local file storage behind an S3 interface | No purchase, simple v1 | Add S3-compatible storage when scale requires |
| D-013 | Own Postfix + provider abstraction | Self-hosted automated mail | SPF/DKIM/DMARC, bounce handling, relay fallback |
| D-014 | Internal click/OTP e-sign in v1 | No licensed Aadhaar eSign ASP purchase | Legal review; DSC/Aadhaar eSign later |
| D-015 | Local AI provider only | Data protection and no external cost | Assistive features only; no autonomous payroll/termination |
| D-016 | Open-source license guardrails | SaaS future; avoid copyleft contamination | Prefer MIT/Apache/BSD; legal review for AGPL/LGPL |
| D-017 | English UI v1, i18n-ready | Fastest launch | `en-IN` formatting; Hindi/regional later |
| D-018 | All work inside `/Volumes/VivekJindal/HRMS` | User constraint | No external edits without approval |
| D-019 | Ponytail full/ultra execution | Smallest complete change; no speculative frameworks | Never cut security, validation, accessibility, statutory correctness |
| D-020 | Approval gates per phase | Prevent scope creep and unsafe releases | No next phase until gate evidence is recorded |

## Defaults

| Area | Default |
| --- | --- |
| Fiscal year | April 1 to March 31 |
| Timezone | Store UTC; display Asia/Kolkata |
| Currency | INR; PostgreSQL `numeric(14,2)` |
| Payroll frequency | Monthly |
| Bank payment | NEFT file initially; RTGS/UPI adapters later |
| Employee identity | Public UUID; internal bigint joins |
| Tenant key | Bigint internal; stable UUID public identifier |
| Demo tenant | `DEFAULT` seed only in dev |
| Demo statutory state | Karnataka (`KA`) in dev only; no production assumption |
| Email domain | Environment-provided; `hrms.local` in dev |
| Server OS | Ubuntu 24.04 LTS assumed; verify before deployment |
| Java runtime | Java 21 bytecode target; build JDK may be newer |
| Browser support | Current Chrome, Edge, Safari, Firefox; mobile responsive |
| Default locale | `en-IN` |
| Notification channels | In-app and email |
| Approval model | Domain state machine plus generic approval tasks |
| File storage | Local encrypted volume; S3-compatible adapter |
| Monitoring | OpenTelemetry metrics/traces; Prometheus-compatible scrape |
| Backups | Encrypted PostgreSQL PITR plus encrypted file backups |
| RPO/RTO | RPO 15 minutes, RTO 4 hours for v1 single server |

## Assumptions

- The current H2 database contains disposable demo data, not production records.
- No production domain, server credentials, or SMTP credentials are required to start Phase 0.
- Company legal name, logo, registered address, and signatory will be supplied before production document generation.
- State(s) of operation and PT/LWF registration details will be supplied before production payroll.
- A CA/labour-law reviewer is available before Phase 3 exit.
- The initial team is 3-4 engineers with part-time product, CA, and legal support.
- Multi-client SaaS is a later phase; v1 must not build billing or tenant provisioning.
- The existing frontend design direction is retained; it must be hardened and made accessible.
- The current package `com.example.hrms` remains until branding is confirmed.

## Non-Blocking Inputs

These are needed before specific gates but must not block Phase 0:

- Company legal name, brand, logo, registered address, signatory.
- States of operation and PT/LWF registrations.
- Sample salary structures and CTC breakups.
- Leave, holiday, shift, and attendance policies.
- Production domain, DNS access, server access, SMTP credentials.
- Existing employee/payroll data and export format.
- CA and labour-law reviewer contacts.

## Change Control

- A decision can change only through a new ADR or an update to this log with a date, owner, and rationale.
- Security controls cannot be weakened for delivery speed without a time-boxed exception and compensating control.
- Payroll statutory changes require CA review and updated golden cases before release.
- All schema changes require a forward-only Flyway migration and a rollback/restore note.
