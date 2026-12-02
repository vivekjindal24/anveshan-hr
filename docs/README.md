# HRMS Documentation

Status: Approved v1.0
Approved: 2026-11-24
Owner: HRMS Engineering
Scope: India-first, self-hosted, tenant-ready HRMS

This directory is the source of truth for product, architecture, security, compliance, payroll, delivery, and operations. Implementation must not diverge from these documents without an ADR or a decision-log update.

## Reading Order

| Order | Document | Purpose |
| --- | --- | --- |
| 1 | `00-decisions.md` | Locked decisions, defaults, assumptions, and change control |
| 2 | `01-prd.md` | Product requirements, personas, journeys, scope, success metrics |
| 3 | `02-architecture.md` | System shape, runtime topology, modules, tenancy, auth, async |
| 4 | `03-data-model.md` | Core entities, relationships, effective dating, retention |
| 5 | `04-api.md` | API conventions, resources, errors, versioning, idempotency |
| 6 | `05-security-threat-model.md` | Threats, controls, ASVS mapping, incident response |
| 7 | `06-india-compliance.md` | DPDP, labour law, PF/ESI/PT/LWF/TDS, records, POSH |
| 8 | `07-payroll-spec.md` | Payroll engine, statutory rules, calculation order, outputs |
| 9 | `08-documents-email.md` | Templates, PDF, e-sign, SMTP, deliverability |
| 10 | `09-test-strategy.md` | Unit, integration, E2E, payroll golden tests, security, performance |
| 11 | `10-operations.md` | Hosting, sizing, backups, DR, monitoring, release, rollback |
| 12 | `11-roadmap.md` | Phases 0-8, gates, dependencies, team assumptions |
| 13 | `12-permissions-matrix.md` | Roles, permissions, data scopes, separation of duties |
| 14 | `13-workflows.md` | State machines, approval chains, notifications |
| 15 | `14-phase-plan.md` | Build-ready phase task breakdown and exit criteria |
| 16 | `adr/` | Architecture decision records |
| 17 | `runbooks/` | Operational procedures |
| 18 | `compliance/` | DPDP and payroll compliance checklists |
| 19 | `payroll/` | Golden cases and payroll validation fixtures |
| 20 | `api/openapi.yaml` | Contract starter; generated OpenAPI becomes authoritative in CI |

## Documentation Rules

- Every material architecture choice requires an ADR.
- Every phase gate requires evidence linked from `14-phase-plan.md`.
- API changes require an `openapi.yaml` update and a contract test.
- Payroll rule changes require a CA-reviewed golden case update.
- Security exceptions require an ADR, owner, expiry date, and compensating control.
- Do not commit secrets, production data, or real employee PII to this directory.
- Use placeholders such as `<COMPANY_NAME>` until the legal name and brand are confirmed.

## Glossary

| Term | Meaning |
| --- | --- |
| Tenant | A client company in the future SaaS model. One tenant exists in v1. |
| Legal entity | A registered company/entity within a tenant. One exists initially. |
| Employee | A person with an employment relationship in the tenant. |
| ESS | Employee Self Service |
| MSS | Manager Self Service |
| F&F | Full and final settlement |
| PT | Professional Tax |
| LWF | Labour Welfare Fund |
| TDS | Tax Deducted at Source |
| RLS | PostgreSQL Row-Level Security |
| BFF | Backend for Frontend |
| ASVS | OWASP Application Security Verification Standard |

## Current Build Gate

Phase 0 is the only active implementation phase until its gate in `14-phase-plan.md` passes. No feature work from Phase 1 onward may bypass the Phase 0 security gate.
