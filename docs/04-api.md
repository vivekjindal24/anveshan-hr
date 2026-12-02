# API Specification

Status: Approved v1.0
Date: 2026-11-24

The OpenAPI file in `docs/api/openapi.yaml` is the contract starter. Generated OpenAPI from the application becomes authoritative in CI. Frontend TypeScript types are generated from OpenAPI.

## 1. Conventions

- Base path: `/api/v1`
- JSON only unless a file download endpoint is used.
- Authentication: BFF session cookie; no bearer tokens in the browser.
- CSRF: `XSRF-TOKEN` cookie plus `X-XSRF-TOKEN` header for state-changing requests.
- Dates: ISO 8601 `YYYY-MM-DD`.
- Timestamps: ISO 8601 UTC with offset.
- Money: JSON number with two decimal places; server uses `BigDecimal`.
- IDs: public UUIDs in API responses; internal bigint IDs are never exposed.
- Pagination: offset-based for admin lists; stable sort required.
- Errors: RFC 7807 `application/problem+json`.
- Idempotency: `Idempotency-Key` required for payroll, settlement, document generation, and email send actions.
- Correlation: `X-Request-Id` accepted or generated; returned in responses and logs.
- Versioning: additive changes preferred; breaking changes require `/api/v2`.
- No client-supplied tenant, legal entity, actor, or scope.

## 2. Standard Response Shapes

### Page

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "sort": "createdAt,desc"
}
```

### Problem

```json
{
  "type": "https://hrms.local/problems/validation",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "instance": "/api/v1/employees",
  "code": "VALIDATION_ERROR",
  "errors": [
    { "field": "dateOfJoining", "message": "Must be in the past or present" }
  ],
  "traceId": "..."
}
```

### Action Result

```json
{
  "id": "uuid",
  "status": "APPROVED",
  "version": 3,
  "message": "Approved"
}
```

## 3. Authentication and Session

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/auth/session` | Current user, tenant, roles, permissions, scopes |
| POST | `/api/v1/auth/logout` | Invalidate session |
| GET | `/api/v1/auth/csrf` | CSRF token metadata |
| GET | `/oauth2/authorization/keycloak` | Start OIDC login |
| GET | `/login/oauth2/code/keycloak` | OIDC callback handled by BFF |

The SPA never receives access or refresh tokens. Keycloak handles password reset, MFA enrollment, and account recovery.

## 4. Core HR

| Method | Path | Permission |
| --- | --- | --- |
| GET | `/api/v1/me` | authenticated |
| GET | `/api/v1/employees` | `employee:read` + scope |
| POST | `/api/v1/employees` | `employee:create` |
| GET | `/api/v1/employees/{id}` | `employee:read` + scope |
| PATCH | `/api/v1/employees/{id}` | `employee:update` + scope |
| GET | `/api/v1/employees/{id}/job-history` | `employee:read` |
| GET | `/api/v1/employees/{id}/compensation` | `compensation:read` |
| GET | `/api/v1/employees/{id}/statutory-profile` | `statutory:read` |
| GET | `/api/v1/org-units` | `org:read` |
| POST | `/api/v1/org-units` | `org:manage` |
| GET | `/api/v1/positions` | `org:read` |
| POST | `/api/v1/positions` | `org:manage` |
| POST | `/api/v1/employees/import` | `employee:import` |
| GET | `/api/v1/employees/import/{jobId}` | `employee:import` |

## 5. Onboarding

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/offers` | List offers |
| POST | `/api/v1/offers` | Create offer |
| POST | `/api/v1/offers/{id}/submit` | Submit for approval |
| POST | `/api/v1/offers/{id}/approve` | Approve |
| POST | `/api/v1/offers/{id}/send` | Generate PDF and email |
| POST | `/api/v1/offers/{id}/accept` | Record acceptance |
| POST | `/api/v1/offers/{id}/decline` | Record decline |
| POST | `/api/v1/offers/{id}/convert` | Convert to employee and onboarding |
| GET | `/api/v1/onboarding/cases` | List cases |
| GET | `/api/v1/onboarding/cases/{id}` | Case detail |
| POST | `/api/v1/onboarding/tasks/{id}/complete` | Complete task |
| POST | `/api/v1/onboarding/cases/{id}/complete` | Complete onboarding |

## 6. Documents and E-sign

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/document-templates` | List templates |
| POST | `/api/v1/document-templates` | Create template |
| POST | `/api/v1/document-templates/{id}/publish` | Publish version |
| POST | `/api/v1/documents/generate` | Generate document |
| GET | `/api/v1/documents/{id}` | Metadata |
| GET | `/api/v1/documents/{id}/download` | Signed download |
| POST | `/api/v1/esign/envelopes` | Create envelope |
| POST | `/api/v1/esign/envelopes/{id}/send` | Send signing link |
| POST | `/api/v1/esign/envelopes/{id}/sign` | Sign with OTP |
| GET | `/api/v1/verify/{token}` | Public verification |

## 7. Leave and Attendance

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/leave/types` | Leave types |
| GET | `/api/v1/leave/balances` | Balances for scope |
| POST | `/api/v1/leave/requests` | Apply |
| POST | `/api/v1/leave/requests/{id}/approve` | Approve |
| POST | `/api/v1/leave/requests/{id}/reject` | Reject |
| POST | `/api/v1/leave/requests/{id}/cancel` | Cancel |
| GET | `/api/v1/attendance/records` | Attendance |
| POST | `/api/v1/attendance/punch` | Punch in/out |
| POST | `/api/v1/attendance/import` | Biometric import |
| POST | `/api/v1/attendance/regularizations` | Request regularization |
| POST | `/api/v1/attendance/regularizations/{id}/approve` | Approve |
| POST | `/api/v1/attendance/close` | Monthly close |
| GET | `/api/v1/holidays` | Holiday calendar |

## 8. Payroll

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/payroll/components` | Salary components |
| POST | `/api/v1/payroll/components` | Create component |
| GET | `/api/v1/payroll/structures` | Salary structures |
| POST | `/api/v1/payroll/structures` | Create structure |
| GET | `/api/v1/payroll/runs` | List runs |
| POST | `/api/v1/payroll/runs` | Create draft |
| POST | `/api/v1/payroll/runs/{id}/validate` | Validate inputs |
| POST | `/api/v1/payroll/runs/{id}/approve` | Approve |
| POST | `/api/v1/payroll/runs/{id}/process` | Process |
| POST | `/api/v1/payroll/runs/{id}/lock` | Lock |
| POST | `/api/v1/payroll/runs/{id}/bank-file` | Generate bank file |
| GET | `/api/v1/payroll/payslips` | Payslips |
| GET | `/api/v1/payroll/payslips/{id}/download` | Payslip PDF |
| GET | `/api/v1/payroll/compliance-calendar` | Compliance calendar |
| POST | `/api/v1/payroll/statutory-returns/{id}/file` | Record filing |
| GET | `/api/v1/payroll/tax/declarations` | Tax declarations |
| POST | `/api/v1/payroll/tax/declarations` | Submit declaration |

## 9. Offboarding

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/offboarding/cases` | List cases |
| POST | `/api/v1/offboarding/cases` | Initiate exit |
| POST | `/api/v1/offboarding/cases/{id}/approve` | Approve |
| POST | `/api/v1/offboarding/cases/{id}/reject` | Reject |
| POST | `/api/v1/offboarding/cases/{id}/withdraw` | Withdraw |
| GET | `/api/v1/offboarding/cases/{id}/clearance` | Clearance items |
| POST | `/api/v1/offboarding/clearance/{id}/complete` | Complete item |
| GET | `/api/v1/offboarding/cases/{id}/settlement` | Settlement preview |
| POST | `/api/v1/offboarding/cases/{id}/settle` | Approve settlement |
| POST | `/api/v1/offboarding/cases/{id}/complete` | Complete exit |
| GET | `/api/v1/offboarding/cases/{id}/letters` | Exit letters |

## 10. Reports and Admin

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/reports` | Report catalog |
| POST | `/api/v1/reports/{key}/run` | Run report |
| GET | `/api/v1/reports/runs/{id}/download` | Download export |
| GET | `/api/v1/admin/users` | Users |
| GET | `/api/v1/admin/roles` | Roles |
| GET | `/api/v1/admin/permissions` | Permissions |
| GET | `/api/v1/admin/audit` | Audit search |
| GET | `/api/v1/admin/jobs` | Background jobs |
| GET | `/actuator/health` | Restricted health probe |

## 11. Error Codes

| Code | HTTP | Meaning |
| --- | --- | --- |
| `VALIDATION_ERROR` | 400 | Field or request validation |
| `UNAUTHENTICATED` | 401 | No valid session |
| `FORBIDDEN` | 403 | Permission or scope denied |
| `NOT_FOUND` | 404 | Resource absent or cross-tenant |
| `CONFLICT` | 409 | Version, duplicate, or state conflict |
| `IDEMPOTENCY_CONFLICT` | 409 | Same key, different payload |
| `UNPROCESSABLE` | 422 | Business rule violation |
| `RATE_LIMITED` | 429 | Too many requests |
| `INTERNAL_ERROR` | 500 | Unexpected failure; no stack trace |

## 12. Security Requirements

- All state-changing endpoints require CSRF.
- All list endpoints enforce tenant and data scope.
- Sensitive reads are audited.
- File downloads use short-lived signed URLs.
- No endpoint accepts `tenantId` or `actorId` from the client.
- Generic CRUD endpoints are prohibited for sensitive domains.
- Error responses never expose SQL, stack traces, secrets, or cross-tenant existence.
- Rate-limit authentication, file downloads, exports, and public verification.
