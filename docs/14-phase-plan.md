# Phase Plan

Status: Approved v1.0
Date: 2026-11-24

This is the build-ready execution plan. Do not start a phase until the previous gate evidence is recorded.

## Phase 0 — Foundation, Docs, Security

Duration: 2 weeks

### Tasks

1. Git/repo hygiene: `.gitignore`, `.gitattributes`, remove AppleDouble, H2 files, generated artifacts.
2. Create docs and freeze contracts.
3. Upgrade Java 21/Spring Boot 4.x; preserve Jakarta contracts; remove H2 runtime; PostgreSQL/Flyway/Testcontainers.
4. Add Keycloak/BFF authentication; remove custom JWT and default credentials.
5. Add tenant/RLS/audit/permission foundation.
6. Replace sensitive generic CRUD with typed services and explicit permissions.
7. Fix all P0/P1 audit findings.
8. Add Docker Compose, Caddy, Keycloak, Mailpit/Postfix, backups, CI, staging.
9. Add authorization/tenant isolation tests.
10. Pass Phase 0 gate.

### Deliverables

- `docs/` complete.
- PostgreSQL/Flyway schema foundation.
- Keycloak login with MFA.
- Tenant/RLS/audit/permission base.
- Compose dev/prod stacks.
- CI and staging.
- P0/P1 remediation evidence.

### Exit Gate

- Clean-machine Compose startup.
- Keycloak login; no seeded credentials; no secrets in repo.
- Flyway migrates empty DB; no H2.
- RLS/cross-tenant tests pass.
- `./mvnw verify`, frontend typecheck/build, security scans pass.
- Backup restore drill passes.
- Docs approved.

## Phase 1 — Core HR, Onboarding, Documents, Email

Duration: 4 weeks

### Tasks

1. Core HR tables and effective-dated history.
2. Org units, job family/profile, positions, grades, cost centers.
3. Employee APIs with DTOs, scopes, search, pagination, bulk import.
4. Offer workflow, PDF, e-sign, email, conversion.
5. Onboarding cases, tasks, verification, probation.
6. Document templates, generation, storage, AV scan, signed download, verification.
7. Workflow definitions and approval tasks.
8. Frontend app shell, BFF session, employee directory/profile, onboarding, documents.
9. Tests: offer-to-onboarding E2E, RBAC, tenant isolation, accessibility.

### Exit Gate

- Offer-to-onboarding works end to end.
- Documents generated/signed/emailed/audited.
- Employee history and permissions correct.
- Security and accessibility checks pass.

## Phase 2 — Leave and Attendance

Duration: 4 weeks

### Tasks

1. Leave types, policies, accrual, ledger, carry-forward, encashment.
2. Requests, approvals, cancellation, retrospective, holidays.
3. Shifts, rosters, punches, biometric import, regularization, overtime.
4. Daily/monthly close and payroll inputs.
5. Notifications and escalation.
6. Frontend employee/manager/HR leave and attendance.
7. Tests for accrual, LOP, holidays, timezones, payroll reconciliation.

### Exit Gate

- Leave and attendance E2E pass.
- Ledger and payroll inputs reconcile.
- Policy edge cases pass.

## Phase 3 — India Payroll and Compliance

Duration: 8 weeks + 2 payroll cycles

### Tasks

1. Salary components/structures/employee compensation.
2. Statutory rule sets by FY/state/version.
3. PF/EPS/EDLI/admin/VPF, ESI, PT, LWF, bonus, gratuity.
4. TDS, declarations, proofs, 24Q, Form 16, 26AS/AIS.
5. Payroll run workflow, maker-checker, lock, supplemental runs.
6. Payslips, bank file, statutory returns, compliance calendar.
7. Frontend payroll admin, declarations, payslips, reports.
8. Golden tests, parallel runs, 100k load test, CA sign-off.

### Exit Gate

- CA-approved golden tests.
- Two parallel cycles with zero unexplained variance.
- 100k payroll under 2 hours.
- Bank/statutory outputs validated.
- Payroll security review complete.

## Phase 4 — Offboarding and F&F

Duration: 4 weeks

### Tasks

1. Exit cases and approvals.
2. Clearance checklist and asset recovery.
3. F&F, gratuity, leave encashment, notice recovery.
4. Relieving/experience/Form 16 documents.
5. Access revocation and user deactivation.
6. Frontend employee/manager/HR exit.
7. Tests for gratuity, negative net, rehire, access revocation.

### Exit Gate

- Exit-to-relieving E2E pass.
- F&F reconciles with payroll.
- Access revoked immediately.
- Documents delivered and audited.

## Phase 5 — ESS/MSS, Reporting, Analytics, Service Desk, Pilot

Duration: 4 weeks

### Tasks

1. ESS modules: profile, documents, leave, attendance, payslips, tax, requests, helpdesk.
2. MSS: team dashboard, approvals, reports.
3. Reports and exports with row-level security.
4. Analytics read models.
5. Service desk and local AI triage.
6. Notification preferences.
7. Pilot, UAT, training, DAST/pen test, restore drill.

### Exit Gate

- Pilot UAT signed off.
- No P0/P1 security findings.
- Restore drill passes.
- Runbooks and training complete.
- Go-live gate approved.

## Phase 6 — Talent Suite

Duration: 8-12 weeks post-v1

### Modules

- Recruitment and candidate pipeline.
- Performance and goals.
- Learning.
- Compensation planning.
- Benefits.
- Workforce planning.
- Engagement.
- Advanced analytics.

### Exit Gate

- Each module has typed data, APIs, permissions, workflows, tests, docs.
- No regression in v1 payroll/HR.
- Security and accessibility reviews pass.

## Phase 7 — Multi-Client SaaS

Duration: 8-12 weeks post-v1

### Tasks

1. Tenant provisioning/configuration/branding.
2. Plans, usage metering, GST invoices, payments, dunning.
3. SSO/SAML/SCIM, public API/webhooks, sandbox.
4. Per-tenant keys and isolation hardening.
5. Support access with consent and audit.
6. DPDP processor, DPAs, subprocessors.
7. SOC 2/ISO 27001 readiness.
8. HA/read replicas/partitioning.

### Exit Gate

- First external tenant live.
- Isolation tests pass.
- Billing and support runbooks ready.
- Security/compliance review complete.

## Phase 8 — Continuous Hardening

Ongoing

- Monthly scans.
- Quarterly restore/access review.
- Annual pen test.
- Annual statutory rule review.
- Capacity/cost optimization.
- Incident postmortems and runbook updates.

## Definition of Done

Every task:

- Code reviewed.
- Unit/integration tests.
- Authorization/tenant tests.
- Migration and rollback note.
- Docs updated.
- Security scan clean or exception approved.
- Accessibility checked for UI.
- Observability added.
- Feature flag/rollback path where risky.
- Gate evidence recorded.

## Phase 0 Gate Evidence

Last updated: 2026-12-03

Previously verified locally (recorded 2026-11-26):

- Compose stack healthy: PostgreSQL, Keycloak, Keycloak DB, Mailpit, app, and Caddy; worker remains running with `spring.main.keep-alive=true`.
- Keycloak OIDC login through Caddy succeeded for a temporary local `hr-admin` user. Session returned tenant `DEFAULT` and `ROLE_HR`; `/api/employees` returned only tenant `DEFAULT` rows.
- Backend suite passes: 14 tests, including non-superuser RLS isolation, cross-tenant read/write/update/delete denial, API authentication, CSRF, RBAC, and empty-database Flyway migration.
- `./mvnw -B verify`, frontend typecheck, frontend production build, `npm audit --audit-level=high` (0 vulnerabilities), and Trivy secret scan pass.
- Caddy serves the SPA and proxies APIs; unauthenticated `/api/employees` returns 401 instead of SPA HTML.
- `docker compose config --quiet` passes.
- Restore drill passed: `pg_dump`/`pg_restore` into isolated `hrms_restore_drill` matched source counts (employees 3, users 1, tenants 1, Flyway history 2) and restored 27 RLS policies.

Additional checks completed on 2026-12-02:

- The Keycloak MFA bootstrap runs idempotently and binds the custom browser flow. Temporary ordinary and privileged users were tested without TOTP; ordinary login succeeded and privileged login required enrollment. After enrollment, both users were prompted for OTP and completed login without a second OTP prompt. Test users were removed.
- `./mvnw -B verify` passed all 19 tests with Docker-backed integration tests. Frontend typecheck, production build, all six automated accessibility checks, and `npm audit --audit-level=high` passed.
- An isolated clean-volume Compose stack built and started; app health and API authentication were checked in one run. A complete smoke test including scanner and email delivery did not finish: a later attempt was interrupted and running both stacks exhausted the local Docker VM's resources. The isolated test containers and volumes were removed without removing the existing stack's volumes.
- CI run [46973887127](https://github.com/vivekjindal24/anveshan-hr/actions/runs/46973887127) passed backend/frontend checks, Dependency-Check, secret scanning, Compose configuration, and the clean-volume startup, OIDC, ClamAV test-signature, and worker-to-Mailpit delivery checks. Trivy passed for every scanned image except Keycloak 26.8.2: it reports CVE-2026-119373, CVE-2026-119379, and CVE-2026-119586 in `sqlite-libs` 3.34.1-11.el9_8 (fixed version 3.34.1-12.el9_9), and CVE-2026-102554 in Guava 33.6.0-jre (Trivy lists 33.7.2-android; Keycloak's issue lists 33.7.2-jre). Keycloak's latest stable release remains 26.8.2.

Open before Phase 0 sign-off:

- User decision recorded 2026-12-03: wait for an official Keycloak image fix; do not build a custom image or suppress findings.
- The Keycloak 26.8.2 Trivy scan still fails on the findings listed above. Keycloak maintainers say official images are rebuilt when base-package fixes become available ([issue 55644](https://github.com/keycloak/keycloak/issues/55644)); the current image still contains the vulnerable SQLite package. The Guava issue is labeled `status/not-vulnerable` upstream ([issue 54855](https://github.com/keycloak/keycloak/issues/54855)), with the maintainer noting exposure would require an extension to deserialize the affected Guava structures. No project risk exception has been approved. Use an upstream-fixed image before sign-off; do not suppress findings.
- Interim Restic automation is implemented: scripts stage custom-format dumps of both databases, include document storage and non-secret deployment configuration, and systemd timers schedule backups and repository checks. It is not production-verified: offsite credentials/repository are provisioned out of band, no scheduled backup or isolated restore has been run, and Restic snapshots do not provide the target pgBackRest/WAL point-in-time recovery. The backup restore drill gate remains open.


## Phase 1 Gate Evidence

Last updated: 2026-12-02

Previously verified locally (recorded 2026-11-27):

- Flyway migration `V3` creates org units, job families, grades, job profiles, positions, cost centers, effective-dated job/compensation history, employee import jobs, offers, onboarding cases/tasks, document templates/instances, e-sign envelopes, workflow definitions/instances, and outbox events; new tenant tables have RLS policies and `audit_events` remains append-only.
- Backend suite passes: 16 tests. `Phase1WorkflowTest` covers offer creation, submission, approval, PDF generation, e-sign envelope send/sign, offer acceptance, conversion to employee + onboarding case, all onboarding tasks, case completion, employee activation, job/compensation history, signed document download, public verification, and audit/outbox assertions. A second test confirms `ROLE_EMPLOYEE` receives 403 when creating an offer.
- Existing RLS/cross-tenant, API authentication, CSRF, RBAC, and empty-database Flyway tests still pass.
- `./mvnw -B verify` passes.
- Frontend includes Offers, Onboarding, Documents, a public `/sign/{token}` signing page, and employee profile/history views; `npm run typecheck` and `npm run build` pass; `npm audit --audit-level=high` reports 0 vulnerabilities.
- E-sign emails link to the hosted `/sign/{token}` page, which shows the document summary, collects OTP and consent, and reports success, expiry, or invalid-link states; `Phase1WorkflowTest` asserts the outbox payload uses the `/sign/` route.
- Document flow uses encrypted local storage, signed download tokens, public verification tokens, BCrypt OTP for e-sign, PDF signature certificate pages, and audit/outbox records.
- Permissions are enforced through `@permissions` for org, employee, offer, onboarding, document, and e-sign operations.

Additional checks completed on 2026-12-02:

- `ClamAvDocumentScannerTest` passes (3 tests): clean file framing, malware rejection, and fail-closed scanner outage.
- Frontend production build passes; axe WCAG 2.1/2.2 AA checks pass for Offers, Onboarding, Employee Profile, Documents, and public Signing.
- Keyboard smoke test passes for the Documents skip-to-content link.
- CI run [46972909695](https://github.com/vivekjindal24/anveshan-hr/actions/runs/46972909695) passed the clean-volume deployment, ClamAV test-signature detection, and outbox-worker-to-Mailpit SMTP delivery checks.
- The running ClamAV service detected the EICAR-compatible test signature locally.

Open before Phase 1 sign-off:

- Automated accessibility checks pass locally; a manual screen-reader audit remains open.
- The existing local app and worker containers are older builds and their database is at Flyway version 2. Phase 1's version 3 migration and application image have been tested in isolation but are not yet deployed to that existing stack; back up the existing database before upgrading it.
- Production object storage and external e-sign provider integration remain out of scope for this phase.

## Current Status

| Phase | Status |
| --- | --- |
| 0 | In progress - clean-volume CI and most security scans pass; Keycloak image findings and production backup/restore evidence remain open |
| 1 | In progress - core workflows, clean-volume ClamAV/Mailpit checks, and local axe checks pass; manual screen-reader review and the Phase 0 gate remain open |
| 2-8 | Not started |

Update this table as work progresses.
