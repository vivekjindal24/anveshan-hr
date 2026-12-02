# Test Strategy

Status: Approved v1.0
Date: 2026-11-24

## 1. Objectives

- Prevent security regressions.
- Prove payroll correctness before production.
- Verify tenant and scope isolation.
- Ensure hire-to-retire workflows work end to end.
- Validate performance at 100k employees.
- Produce evidence for every phase gate.

## 2. Test Pyramid

| Layer | Scope | Tools |
| --- | --- | --- |
| Unit | Services, rules, validators, calculators | JUnit 5, AssertJ, jqwik where useful |
| Integration | Repositories, RLS, APIs, Keycloak, outbox | Testcontainers PostgreSQL, MockMvc, Keycloak container |
| Contract | OpenAPI compatibility and generated types | springdoc, openapi-diff, openapi-typescript |
| E2E | Browser journeys | Playwright |
| Security | SAST, DAST, dependencies, secrets, containers | Semgrep, ZAP, dependency-check, Trivy, gitleaks |
| Performance | API and payroll batch | k6 or Gatling |
| Accessibility | Automated and manual | axe, keyboard, screen reader |
| Operations | Backup, restore, failure modes | scripts and drills |

## 3. Unit Tests

Required:

- Payroll component calculation.
- PF/EPS/EDLI/admin/VPF.
- ESI eligibility and contributions.
- PT/LWF state rules.
- TDS projection, slabs, rebate, surcharge, cess, marginal relief.
- Bonus and gratuity.
- Proration, LOP, overtime, arrears, negative net.
- Leave accrual, carry-forward, expiry, encashment.
- Attendance close and regularization.
- State machines and permission policies.
- Encryption, masking, and redaction.
- Document merge fields and hash.

## 4. Integration Tests

- PostgreSQL migrations from empty database.
- RLS with two tenants.
- Repository tenant scoping.
- API authorization matrix.
- Keycloak login/session/CSRF.
- Outbox dispatch and retry.
- Email send with a test SMTP server.
- File storage, ClamAV streaming protocol and fail-closed behavior, signed URL.
- Document generation.
- Payroll batch checkpoint/restart.
- Audit log append-only behavior.

## 5. Contract Tests

- OpenAPI schema validation.
- Breaking-change detection.
- Frontend generated types match API.
- Error response shape.
- Pagination and idempotency behavior.
- Deprecation policy.

## 6. E2E Journeys

1. Offer -> approve -> PDF -> e-sign -> email -> convert employee -> onboarding complete.
2. Employee applies leave -> manager approves -> balance ledger updates -> payroll input.
3. Attendance punch/import -> regularization -> monthly close -> LOP.
4. Payroll draft -> validate -> approve -> process -> payslip -> bank file.
5. Resignation -> approval -> clearance -> settlement -> relieving letter -> access revoked.
6. Employee downloads own document; another employee cannot.
7. Manager sees team only; HR sees department/legal entity as permitted.
8. Tenant A cannot access Tenant B.

## 7. Security Tests

- Authentication bypass attempts.
- Expired/invalid session returns 401, not 500.
- CSRF required for state-changing requests.
- IDOR across employees, documents, payslips.
- Cross-tenant access returns 404.
- Mass assignment blocked.
- File upload validation and AV scan.
- Signed URL expiry.
- Rate limits.
- Sensitive data masking and log redaction.
- Dependency/container/secret scans.
- DAST against staging before each gate.
- Penetration test before go-live and annually.

## 8. Payroll Golden Tests

- One fixture per financial year/state/regime.
- Input: employee profile, salary structure, attendance/leave, declarations, previous payroll.
- Expected: gross, PF, ESI, PT, LWF, TDS, deductions, net, employer cost, statutory outputs.
- CA-reviewed and versioned.
- Any rule change requires updated fixture and CA sign-off.
- Parallel run compares legacy/manual payroll to system output and explains every variance.

## 9. Performance Tests

Targets:

- Common reads p95 under 500 ms.
- 100k payroll under 2 hours on target hardware.
- 5k concurrent sessions without error.
- Bulk payslip PDF/email queue drains within defined window.
- Report exports asynchronous with progress.

Tests:

- k6/Gatling API load.
- Spring Batch 100k fixture with checkpoint/restart.
- Database query plans for top queries.
- Outbox lag under load.
- File download concurrency.
- Mail queue backpressure.

## 10. Accessibility Tests

- axe automated checks in CI for offers, onboarding, employee profile, documents, and public signing.
- Keyboard-only navigation.
- Focus order and visible focus.
- Screen-reader checks for forms, tables, dialogs.
- Color contrast.
- Error announcement and field associations.
- WCAG 2.1 AA target.

## 11. Test Data

- Factories and fixtures; no production PII.
- Two tenants, multiple legal entities, org hierarchy, managers.
- Employees across states, salary structures, tax regimes.
- Payroll edge cases.
- Documents with synthetic data.
- Test data cleanup and deterministic IDs where needed.

## 12. CI Gates

Every PR:

- Compile and unit tests.
- Integration tests with Testcontainers.
- Frontend typecheck/build/unit tests.
- OpenAPI contract check.
- SAST, dependency, secret, container scans.
- Authorization/tenant isolation tests.

Nightly:

- Full E2E.
- Performance smoke.
- Dependency and image scans.
- Backup restore check.

Before phase gate:

- Full regression.
- DAST.
- Payroll golden suite.
- Accessibility audit.
- Restore drill.
- Gate evidence recorded in `14-phase-plan.md`.

## 13. Defect Severity

| Severity | Definition | Release Impact |
| --- | --- | --- |
| P0 | Data breach, payroll corruption, outage, privilege escalation | Block release immediately |
| P1 | Major workflow broken, no workaround | Block release |
| P2 | Workaround exists, limited impact | Fix before gate or approved exception |
| P3 | Cosmetic/minor | Backlog |

## 14. Evidence

Store in CI artifacts and link from the phase plan:

- Test reports.
- Coverage.
- Scan reports.
- Payroll parallel-run variance report.
- Performance results.
- Restore drill record.
- Accessibility report.
- Penetration test summary.
