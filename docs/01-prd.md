# Product Requirements Document

Status: Approved v1.0
Date: 2026-11-24
Product: HRMS
Market: India
Model: One company now; tenant-ready for future multi-client SaaS

## 1. Vision

Build a secure, self-hosted HRMS that runs the complete Indian employee lifecycle from offer to relieving letter, with accurate payroll, statutory compliance, documents, email, self-service, and audit. The product should feel like a modern Workday-class system while remaining operable by a startup without per-employee SaaS fees.

## 2. Problem

The current application is a broad prototype with useful screens but unsafe foundations: H2 database, default credentials, hardcoded secrets, incomplete authorization, tenant leakage, generic CRUD for sensitive records, flat payroll, metadata-only documents, and console-only notifications. It cannot be used for real employee or payroll data.

## 3. Goals

- One source of truth for employee master, job, compensation, documents, leave, attendance, payroll, and exit.
- Accurate Indian payroll with PF, ESI, PT, LWF, TDS, bonus, gratuity, and statutory reports.
- Automated offer, appointment, onboarding, payslip, and exit document generation and email.
- Strong tenant isolation, role-based access, auditability, and data protection.
- Self-service for employees and managers.
- Operable on a single self-hosted server with backups and a later HA path.
- Architecture that supports future multi-client SaaS without a rewrite.

## 4. Non-Goals for v1

- Global payroll or multi-country statutory rules.
- Full recruitment, performance, learning, compensation planning, benefits marketplace, or workforce planning.
- Native mobile apps.
- SaaS billing, tenant self-provisioning, marketplace, or partner portal.
- Full BPMN workflow engine, microservices, Kafka, or data warehouse.
- Autonomous AI actions affecting pay, employment, or termination.
- Aadhaar eSign or licensed DSC integration.

## 5. Personas

| Persona | Needs |
| --- | --- |
| Employee | Profile, documents, leave, attendance, payslips, tax declarations, requests, onboarding, exit |
| Manager | Team directory, approvals, attendance, leave, documents, reports |
| HR Executive | Employee records, onboarding, documents, policies, reports |
| HR Admin | Org/job architecture, workflows, document templates, configuration |
| Payroll Admin | Salary structures, payroll inputs, run preparation, payslips |
| Payroll Approver | Validate, approve, lock, release payroll; separation from preparation |
| Finance | Bank files, cost reports, accounting exports |
| IT Admin | Assets, access provisioning, clearance |
| Auditor | Read-only audit and compliance evidence |
| Super Admin | Tenant configuration, break-glass, no routine payroll access |
| Legal/Compliance | Policies, confidential cases, DPDP and labour-law evidence |

## 6. Core Journeys

### 6.1 Hire to Onboard

1. HR creates an offer with CTC structure and approvals.
2. System generates offer letter PDF and sends it for e-sign.
3. Candidate accepts or declines; acceptance is audited.
4. Accepted offer converts to employee and onboarding case.
5. Employee submits documents, bank, PAN, statutory IDs, and acknowledgments.
6. HR verifies; IT assigns assets; manager completes induction.
7. Employee becomes active; probation and confirmation dates are set.

### 6.2 Leave and Attendance

1. Employee applies for leave or regularizes attendance.
2. Manager approves or rejects with audit.
3. Leave ledger, balance, attendance, and payroll inputs update.
4. HR closes the month and resolves exceptions.

### 6.3 Monthly Payroll

1. Payroll Admin locks inputs and validates attendance, leave, arrears, and deductions.
2. System calculates gross, statutory contributions, TDS, deductions, and net.
3. Payroll Approver reviews variance and approves.
4. System locks the run, generates payslips and bank file, and sends payslips.
5. Finance releases payment; statutory returns and challans are tracked.

### 6.4 Exit to Relieving

1. Employee resigns or HR initiates termination/retirement.
2. Manager and HR approve; last working date is set.
3. Clearance tasks run across manager, HR, finance, IT, legal, and assets.
4. F&F is calculated and approved.
5. Relieving and experience letters are generated and emailed.
6. Access is revoked and the employee is marked exited.

### 6.5 Employee Self-Service

- View and update allowed profile fields.
- Download documents and payslips.
- Apply for leave, regularize attendance, submit tax declarations.
- Track onboarding and exit tasks.
- Raise HR/IT tickets.

### 6.6 Manager Self-Service

- View team profile and org chart.
- Approve leave, attendance, onboarding, and exit tasks.
- View team attendance, leave, documents, and reports.

## 7. Functional Requirements

### 7.1 Core HR

- Tenant, legal entity, location, org unit hierarchy, cost center.
- Job family, job profile, position, grade/band, designation.
- Person, employment, job assignment, manager, dotted manager.
- Effective-dated job, manager, compensation, and statutory history.
- Employee status lifecycle and probation/confirmation.
- Emergency contacts, education, experience, skills.
- Bulk CSV import with dry-run and error report.

### 7.2 Onboarding

- Offer creation, approval, PDF, e-sign, email, acceptance, conversion.
- Onboarding case and task templates by employment type/location.
- Document collection, verification, bank/statutory details, policy acknowledgments.
- Asset assignment and induction.
- Candidate data retention and consent.

### 7.3 Documents

- Versioned templates with merge fields.
- Offer, appointment, confirmation, transfer, promotion, salary revision, warning, exit, relieving, experience, Form 16.
- PDF generation, hash, QR verification, audit.
- Internal e-sign with OTP and consent.
- Storage, virus scan, signed download, retention, legal hold.

### 7.4 Email and Notifications

- Transactional outbox, SMTP, templates, attachments, retries, dead-letter.
- Delivery/bounce tracking.
- In-app notifications and preferences.
- SPF/DKIM/DMARC and reputation monitoring.

### 7.5 Leave

- Leave types, policies, accrual, proration, probation, carry-forward, expiry, encashment, comp-off.
- Balance ledger, requests, half-days, cancellation, retrospective requests.
- Holiday calendars, weekly offs, state holidays.
- Manager/HR approvals and escalation.
- Year-end close and liability report.

### 7.6 Attendance

- Shifts, rosters, grace, half-day, overtime, WFH/on-duty.
- Web punch, biometric import, regularization.
- Daily/monthly close and payroll inputs.
- Team and HR dashboards.

### 7.7 Payroll

- Salary components, structures, employee compensation.
- PF, EPS, EDLI, admin charges, VPF.
- ESI, PT, LWF, TDS, bonus, gratuity, minimum wages.
- Attendance/leave inputs, arrears, loans/advances, reimbursements.
- Payroll run states, maker-checker, lock, supplemental runs.
- Payslips, bank files, statutory returns, compliance calendar.
- Form 12BB, 12BA, 24Q, Form 16, 26AS/AIS reconciliation.

### 7.8 Offboarding

- Resignation, termination, retirement, fixed-term end, absconding.
- Notice period, buyout, last working date.
- Clearance checklist and asset recovery.
- F&F, gratuity, leave encashment, notice recovery.
- Relieving/experience letters and access revocation.

### 7.9 ESS/MSS

- Employee profile, documents, leave, attendance, payslips, tax declarations, requests, onboarding, exit, helpdesk.
- Manager team dashboard, approvals, team attendance/leave, reports.

### 7.10 Reporting

- Headcount, joiners/leavers, attrition, diversity, org chart, span of control.
- Leave liability, attendance/LOP, payroll cost, salary register, bonus/gratuity.
- PF/ESI/PT/LWF/TDS reports, compliance dashboard, document expiry, audit.
- CSV/XLSX/PDF exports with permissions and audit.

### 7.11 Admin

- Tenant/legal entity/location/org configuration.
- Users, roles, permissions, data scopes.
- Workflow definitions, approval chains, delegation.
- Document templates, email templates, statutory rule sets.
- Audit log, system health, background jobs.

## 8. Non-Functional Requirements

### Security

- OWASP ASVS Level 2 target.
- Keycloak OIDC + BFF; MFA for privileged roles.
- No tokens in browser storage.
- Tenant isolation enforced in app and PostgreSQL RLS.
- Field encryption for Aadhaar/PAN/bank; masking by default.
- Append-only audit log.
- TLS, secure headers, rate limits, CSRF, CORS allowlist.
- SAST, DAST, dependency/container scanning, SBOM.

### Performance

- Common reads p95 under 500 ms.
- 100k employee payroll under 2 hours on target hardware.
- Async PDF/email generation.
- Pagination and indexes on all list endpoints.
- Load test 1k and 5k concurrent sessions.

### Availability and Recovery

- v1 target 99.5% availability on single server.
- RPO 15 minutes; RTO 4 hours.
- Encrypted backups and quarterly restore drills.
- HA path documented for later.

### Accessibility and UX

- WCAG 2.1 AA.
- Keyboard navigation, focus states, semantic landmarks.
- Responsive ESS/MSS.
- Clear error, loading, empty, and permission-denied states.
- `en-IN` date, number, and currency formatting.

### Compliance

- DPDP Act 2023 readiness: notice, purpose, consent, DSR, retention, breach response, processor register.
- Labour codes and state rules verified at build time.
- PF/ESI/PT/LWF/TDS records and returns.
- POSH policy acknowledgment and confidential case handling where applicable.
- Legal review of documents, e-sign, and retention.

## 9. Success Metrics

- Payroll parallel run: zero unexplained variance for two cycles.
- Employee master data completeness above 98%.
- Offer-to-onboarding cycle time reduced and fully auditable.
- Payslip and document delivery success above 99%.
- No P0/P1 security findings at go-live.
- Backup restore proven within RTO.
- Support tickets per 100 employees trending down after hypercare.

## 10. Release Criteria

- Phase 0 security gate passed.
- Hire-to-onboard, leave/attendance, payroll, and exit flows pass UAT.
- CA payroll sign-off.
- Legal/DPDP review.
- DAST/penetration test issues closed or accepted.
- Backup restore drill passed.
- Runbooks and training complete.
- Pilot with 50-100 employees successful.
