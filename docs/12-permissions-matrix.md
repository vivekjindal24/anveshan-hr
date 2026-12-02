# Permissions Matrix

Status: Approved v1.0
Date: 2026-11-24

## 1. Roles

| Role | Purpose |
| --- | --- |
| EMPLOYEE | Self-service |
| MANAGER | Team approvals and visibility |
| HR_EXEC | HR operations |
| HR_ADMIN | HR configuration and administration |
| PAYROLL_ADMIN | Payroll preparation |
| PAYROLL_APPROVER | Payroll approval and release |
| FINANCE | Bank files and finance reports |
| IT_ADMIN | Assets and access provisioning |
| AUDITOR | Read-only audit and compliance |
| LEGAL_COMPLIANCE | Policies, documents, confidential cases |
| SUPER_ADMIN | Tenant configuration and break-glass |
| SYSTEM_WORKER | Internal async processing |

## 2. Permissions

Format: `resource:action`.

### Employee

`employee:read`, `employee:create`, `employee:update`, `employee:import`, `employee:export`, `employee:read_sensitive`, `employee:deactivate`.

### Organization

`org:read`, `org:manage`, `position:manage`, `job:manage`.

### Onboarding

`offer:read`, `offer:create`, `offer:approve`, `offer:send`, `onboarding:read`, `onboarding:manage`, `onboarding:complete`.

### Documents

`document:read`, `document:generate`, `document:template_manage`, `document:download`, `document:void`, `esign:create`, `esign:send`, `esign:sign`.

### Leave and Attendance

`leave:read`, `leave:apply`, `leave:approve`, `leave:manage_policy`, `attendance:read`, `attendance:punch`, `attendance:regularize`, `attendance:approve`, `attendance:manage_shift`, `attendance:close`.

### Payroll

`payroll:read`, `payroll:prepare`, `payroll:approve`, `payroll:release`, `payroll:export`, `payroll:manage_rules`, `payroll:view_sensitive`, `tax:read`, `tax:approve`, `bank_file:generate`, `bank_file:approve`.

### Offboarding

`offboarding:read`, `offboarding:initiate`, `offboarding:approve`, `offboarding:clearance`, `offboarding:settle`, `offboarding:complete`, `offboarding:letters`.

### Reporting

`report:read`, `report:export`, `report:schedule`, `audit:read`, `audit:export`.

### Admin

`user:manage`, `role:manage`, `permission:manage`, `workflow:manage`, `template:manage`, `config:manage`, `integration:manage`, `break_glass`.

## 3. Data Scopes

| Scope | Meaning |
| --- | --- |
| SELF | The authenticated employee only |
| TEAM | Direct/indirect reports per configured hierarchy |
| DEPARTMENT | Assigned org unit and descendants |
| LEGAL_ENTITY | One legal entity |
| TENANT | All data in the tenant |
| SYSTEM | Worker/system operations only |

Rules:

- Scope is derived server-side from employment and role assignment.
- Scope can be time-bounded.
- Cross-scope access returns 404.
- Manager scope does not automatically grant compensation or statutory ID access.
- HR_ADMIN does not automatically get payroll release.
- SUPER_ADMIN does not automatically get routine payroll data.

## 4. Role Matrix

Legend: R = read, W = write/manage, A = approve, X = export, S = sensitive.

| Resource | EMPLOYEE | MANAGER | HR_EXEC | HR_ADMIN | PAYROLL_ADMIN | PAYROLL_APPROVER | FINANCE | IT_ADMIN | AUDITOR | LEGAL | SUPER |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Own profile | R/W | R/W | R/W | R/W | R | R | R | R | R | R | R |
| Team profile | - | R | R | R | R | R | - | - | R | - | R |
| Employee master | - | - | R/W | R/W | R | R | - | - | R | - | R |
| Sensitive IDs | - | - | S | S | S | S | - | - | - | - | S |
| Compensation | own | team | R | R/W | R/W | R | R | - | R | - | R |
| Org/job | - | R | R | W | R | R | - | - | R | - | R |
| Offers | - | - | R/W/A | R/W/A | - | - | - | - | R | R | R |
| Onboarding | own | team | R/W | R/W | - | - | - | R | R | - | R |
| Documents | own | team | R/W | R/W | R | R | - | - | R | R | R |
| Templates | - | - | R | W/A | - | - | - | - | R | R | R |
| Leave | own | team A | R/W/A | W/A | R | R | - | - | R | - | R |
| Attendance | own | team A | R/W/A | W/A | R | R | - | - | R | - | R |
| Payroll run | own payslip | - | R | R | W | A | R | - | R | - | R |
| Payroll export | own payslip | - | - | - | X | X | X | - | X | - | - |
| Bank file | - | - | - | - | W | A | R/X | - | R | - | - |
| Statutory returns | - | - | R | R | W | A | R | - | R | - | R |
| Exit case | own | team | R/W | R/W/A | R | R | R | R | R | R | R |
| Settlement | own | - | R | R/W | R | A | R | - | R | - | R |
| Reports | own | team | R/X | R/X | R/X | R/X | R/X | - | R/X | R | R |
| Audit | - | - | - | R | - | - | - | - | R/X | - | R |
| Users/roles | - | - | - | W | - | - | - | - | R | - | W |
| Break-glass | - | - | - | - | - | - | - | - | - | - | A |

## 5. Separation of Duties

- Payroll preparer cannot approve or release the same run.
- Payroll approver cannot prepare the same run.
- Settlement preparer cannot approve the same settlement.
- Offer creator cannot be the sole approver for their own offer.
- Template publisher cannot be the only reviewer for legally critical templates.
- Break-glass cannot be used for routine work.

## 6. Field-Level Restrictions

Restricted fields:

- Salary and compensation.
- Bank account and IFSC.
- PAN, Aadhaar, UAN, ESIC IP.
- Tax declarations and proofs.
- Medical/confidential records.
- POSH cases.
- Disciplinary records.
- Payroll bank files.

Controls:

- Masked by default.
- Unmask requires explicit permission, reason, and audit.
- Exports are filtered, watermarked, and audited.
- API responses omit restricted fields unless permitted.
- Logs never include restricted values.

## 7. Testing

- Permission matrix test for every endpoint.
- Scope test with self/team/department/legal entity/tenant.
- Cross-tenant negative tests.
- Separation-of-duties tests.
- Break-glass expiry and audit tests.
- Frontend nav/action hiding tests plus server enforcement.
