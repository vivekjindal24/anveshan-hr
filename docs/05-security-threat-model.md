# Security Threat Model and Controls

Status: Approved v1.0
Date: 2026-11-24
Target: OWASP ASVS Level 2

## 1. Assets

- Employee identity, contact, address, date of birth, gender.
- Aadhaar, PAN, UAN, ESIC IP, bank account, IFSC.
- Salary, compensation history, payslips, tax declarations, proofs.
- Offer letters, appointment letters, exit documents, medical/confidential records.
- Authentication sessions, MFA factors, API credentials, SMTP credentials.
- Payroll bank files and statutory returns.
- Audit logs, backups, encryption keys.

## 2. Trust Boundaries

- Browser to Caddy/BFF.
- BFF to Keycloak.
- BFF/worker to PostgreSQL.
- BFF/worker to file storage.
- Worker to SMTP/Postfix.
- Admin/break-glass access.
- Backup and restore paths.
- Future tenant boundary.

## 3. Threat Actors

- External unauthenticated attacker.
- Authenticated employee attempting privilege escalation or cross-tenant access.
- Malicious/compromised insider with HR, payroll, or admin access.
- Compromised dependency or container image.
- Accidental misuse by HR/payroll staff.
- Ransomware or host compromise.

## 4. STRIDE Analysis

### Spoofing

Threats: credential stuffing, session theft, phishing, MFA bypass, forged JWT.

Controls:
- Keycloak OIDC, PKCE, MFA for privileged roles, brute-force detection.
- BFF HttpOnly/Secure/SameSite session cookie; no browser tokens.
- Session rotation and idle/absolute timeout.
- No custom JWT signing.
- CSRF protection for state-changing requests.
- Step-up authentication for payroll release and termination.

### Tampering

Threats: modified payroll inputs, altered documents, tampered audit log, client-supplied tenant/role.

Controls:
- Server-derived tenant/actor/scope.
- Optimistic locking and immutable locked payroll runs.
- Document hash and template-version snapshot.
- Append-only audit log with hash chain.
- Database constraints, validation, and transactional outbox.
- Signed container images and migration control.

### Repudiation

Threats: user denies approval, payment, document signing, or data change.

Controls:
- Audit every write and sensitive read.
- Capture actor, IP, user agent, request ID, timestamp, before/after (redacted).
- E-sign consent, OTP, timestamp, IP, user agent, document hash.
- Payroll maker-checker and action trail.
- Clock sync and UTC storage.

### Information Disclosure

Threats: cross-tenant access, IDOR, exposed payslips, logs with PII, backup leak, email misdelivery.

Controls:
- App-level tenant/scope checks plus PostgreSQL RLS.
- Public UUIDs, no sequential enumeration.
- Field-level encryption and masking for Aadhaar/PAN/bank.
- Sensitive-read audit.
- Log redaction and no PII in URLs/subjects.
- Encrypted backups; restricted restore access.
- Signed short-lived file URLs; AV scanning.
- Return 404 for cross-tenant resources.

### Denial of Service

Threats: login flooding, export abuse, payroll job overload, large uploads, public verification scraping.

Controls:
- Rate limits at Caddy and app.
- Pagination and max page size.
- Async exports and PDF generation.
- Upload size/type limits and AV scanning.
- Queue backpressure and job timeouts.
- Database connection pool limits.
- Public verification token throttling.

### Elevation of Privilege

Threats: missing authorization, generic CRUD, role confusion, break-glass abuse, SQL injection.

Controls:
- Explicit permission checks on every endpoint.
- No generic CRUD for sensitive domains.
- Parameterized queries via JPA; no string SQL from input.
- Separation of duties for payroll and offboarding.
- Break-glass time-boxed, reason-required, audited.
- ArchUnit boundary tests and authorization tests.
- Dependency and container scanning.

## 5. High-Risk Findings from Current Code

| Finding | Risk | Required Control |
| --- | --- | --- |
| H2 console open, blank `sa`, old H2 | Full database compromise | Remove H2; PostgreSQL; no console |
| Hardcoded JWT secret | Token forgery | Remove custom JWT; Keycloak/BFF |
| Default `admin/admin123`, `hr/hr123` | Immediate admin takeover | Remove seeds; bootstrap admin via env |
| Missing `@PreAuthorize` on approve/reject/payroll/admin | Privilege escalation | Central permission service; endpoint tests |
| Client-controlled tenant in `BaseEntity` | Cross-tenant writes | Server-derived tenant; RLS |
| ESS dashboard loads employee by ID without tenant scope | PII disclosure | Scoped queries; 404 on cross-tenant |
| Asset service unscoped mutation | Cross-tenant data change | Tenant/scope checks |
| Raw user password create/update | Credential exposure | Keycloak identity; no password fields in HR API |
| Stale JWT after deactivation | Continued access | Session revocation; short sessions; user status check |
| Generic offboarding PUT/DELETE | State and audit bypass | Explicit state-transition endpoints |
| Invalid JWT returns 500 | Information leak/availability | 401 problem response |
| Frontend localStorage token | XSS token theft | BFF session; no browser tokens |
| Wildcard CORS | Cross-origin abuse | Same-origin BFF; allowlist dev only |
| Raw exception messages | Info leak | Problem Details; no stack traces |

## 6. Security Controls by Layer

### Edge

- TLS 1.2+; HSTS; secure headers; request size limits.
- Rate limits; bot protection for login and public verification.
- Only required ports exposed; SSH key-only; firewall; fail2ban/CrowdSec.
- Access logs with request IDs; no sensitive query strings.

### Identity

- Keycloak with strong password policy, brute-force detection, MFA.
- Separate privileged roles; no shared accounts.
- Session revocation on deactivation/exit.
- OIDC claims minimal; tenant/roles mapped server-side.
- Admin bootstrap one-time credential rotated immediately.

### Application

- Deny-by-default authorization.
- Method-level permission checks plus service-layer scope checks.
- DTO validation; mass-assignment protection.
- Idempotency for critical actions.
- Optimistic locking.
- Problem Details without internals.
- Sensitive-read audit.
- CSRF for state-changing requests.
- Secure file upload/download.

### Data

- PostgreSQL RLS; application role cannot bypass.
- Encryption at rest for volumes and backups.
- Field encryption for Aadhaar/PAN/bank; masked reads.
- Minimal retention; legal hold.
- Separate migration/admin DB role.
- No production data in dev/test.

### Async and Integrations

- Outbox payloads contain references, not unnecessary PII.
- Worker runs least privilege.
- SMTP credentials restricted.
- Bank files encrypted and access-audited.
- Webhook signatures and replay protection when added.

### Supply Chain

- Lockfiles; dependency scanning; SBOM.
- Container scanning; minimal base images; non-root.
- Signed images; pinned versions.
- Secrets scanning in CI.
- No unreviewed AGPL/LGPL dependencies in the SaaS path.

## 7. ASVS Level 2 Mapping

| ASVS Area | Controls |
| --- | --- |
| Authentication | Keycloak OIDC, MFA, lockout, session rotation |
| Session Management | BFF cookie, HttpOnly/Secure/SameSite, idle/absolute timeout, logout |
| Access Control | Deny-by-default, RBAC/ABAC, tenant/scope tests, no generic CRUD |
| Validation | DTO validation, allowlists, size limits, file type checks |
| Cryptography | TLS, AES-GCM field encryption, Argon2id via Keycloak, key rotation |
| Error Handling | Problem Details, no stack traces, correlation IDs |
| Data Protection | Classification, masking, retention, encrypted backups |
| Communication | TLS, SPF/DKIM/DMARC, signed URLs |
| Malicious Code | AV scanning, CSP, dependency scanning, no eval |
| Business Logic | State machines, idempotency, maker-checker, limits |
| Files | AV, MIME sniffing, size limits, isolated storage, signed URLs |
| API | Versioning, rate limits, schema validation, no mass assignment |
| Configuration | Secrets management, hardened images, no defaults |
| Logging | Security events, audit trail, no sensitive data |

## 8. Incident Response

1. Detect and classify severity.
2. Contain: revoke sessions, disable accounts, isolate host, block IPs.
3. Preserve evidence: audit logs, app logs, database snapshots, images.
4. Eradicate and recover from known-good backups.
5. Notify per DPDP/legal requirements and contractual obligations.
6. Postmortem within 5 business days; corrective actions tracked.
7. Update threat model and tests.

## 9. Security Testing

- SAST on every PR.
- Dependency and secret scanning on every PR and nightly.
- Container scanning on image build.
- DAST against staging before each phase gate.
- Authorization and tenant-isolation test suite on every PR.
- Penetration test before production go-live and annually.
- Backup restore and access-review drills quarterly.
- Payroll release requires security sign-off and separation of duties.

## 10. Exceptions

Any exception requires:
- ADR with risk description.
- Compensating control.
- Owner and expiry date.
- Security review approval.
- Tracking issue and removal plan.
