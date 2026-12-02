# Workflows and State Machines

Status: Approved v1.0
Date: 2026-11-24

## 1. Workflow Principles

- Domain state machines are explicit and enforced in services.
- Generic workflow supports approval tasks, delegation, reminders, and escalation.
- No full BPMN engine in v1.
- Every transition is permission-checked, validated, idempotent where needed, and audited.
- No generic status PUT for sensitive domains.
- Invalid transitions return 409 or 422 with a problem response.
- Optimistic locking prevents lost updates.
- Actions carry a reason where required.

## 2. Employee

```text
PRE_HIRE -> ACTIVE -> PROBATION -> CONFIRMED -> NOTICE -> EXITED
                  \-> SUSPENDED
                  \-> ON_LEAVE
```

Rules:

- Conversion from accepted offer creates `PRE_HIRE` or `ACTIVE` based on joining date.
- Probation and confirmation dates are effective-dated.
- Notice starts on approved exit.
- Exit completion is idempotent and revokes access.
- Rehire creates a new employment, not a mutation of history.

## 3. Offer

```text
DRAFT -> PENDING_APPROVAL -> APPROVED -> SENT -> ACCEPTED -> CONVERTED
                                      \-> DECLINED
                                      \-> EXPIRED
```

Rules:

- Creator cannot be sole approver.
- Sending requires an approved offer and published template.
- Acceptance captures consent, timestamp, IP, and document hash.
- Expiry job runs daily.
- Conversion creates employee/onboarding once; idempotency key required.

## 4. Onboarding

```text
DRAFT -> IN_PROGRESS -> PENDING_VERIFICATION -> READY -> COMPLETED
      \-> CANCELLED
```

Rules:

- Task templates by employment type/location.
- Required documents and verifications block completion.
- Manager, HR, IT tasks can run in parallel.
- Completion sets employee active and confirmation date.

## 5. Leave

```text
DRAFT -> PENDING -> APPROVED
                 \-> REJECTED
                 \-> CANCELLED
                 \-> WITHDRAWN
```

Rules:

- Validate policy, balance, dates, holidays, overlaps, notice, documents.
- Approval writes a ledger entry, not just a balance update.
- Cancellation reverses the ledger.
- Retrospective requests require HR approval.
- Escalation after SLA.

## 6. Attendance Regularization

```text
PENDING -> APPROVED
        \-> REJECTED
        \-> CANCELLED
```

Rules:

- Employee can regularize own attendance within policy.
- Manager approves team requests.
- HR can override with reason.
- Approved regularization updates attendance and payroll inputs.
- Monthly close locks records; corrections require HR.

## 7. Payroll Run

```text
DRAFT -> INPUTS_LOCKED -> VALIDATED -> PENDING_APPROVAL -> APPROVED
      -> PROCESSING -> PROCESSED -> PAID -> CLOSED
      \-> FAILED (retryable)
```

Rules:

- Duplicate legal entity/month/year/run type is blocked.
- Inputs lock after validation snapshot.
- Validation blocks missing statutory data, negative net without approval, and changed inputs.
- Preparer cannot approve/release.
- Processing is chunked and resumable.
- Locked run immutable; corrections via supplemental run.
- Payment evidence recorded before `PAID`.
- Close after statutory outputs and reconciliation.

## 8. Offboarding

```text
PENDING -> APPROVED -> CLEARANCE_IN_PROGRESS -> CLEARANCE_COMPLETE
        -> SETTLED -> COMPLETED
        \-> REJECTED
        \-> WITHDRAWN
```

Rules:

- Last working date and notice period validated.
- Clearance tasks across departments.
- Settlement only after clearance complete.
- Settlement approval requires finance/payroll permission.
- Completion revokes access, deactivates user, recovers assets, and issues letters.
- Negative net requires approval and documented recovery.
- Withdrawal allowed before clearance starts.

## 9. Document

```text
DRAFT -> GENERATED -> SENT -> VIEWED -> SIGNED
      \-> VOID
```

Rules:

- Template must be published.
- Generation stores hash and merge snapshot.
- Sending uses outbox.
- Signing requires consent and OTP.
- Void requires reason and permission; executed copies retained.

## 10. Approval Task

```text
PENDING -> APPROVED
        \-> REJECTED
        \-> DELEGATED
        \-> EXPIRED
```

Rules:

- Assignee can be user, role, manager, or department head.
- Delegation is time-bounded and audited.
- Reminders before due date.
- Escalation after due date.
- Decision idempotent; duplicate approval returns conflict or same result.

## 11. Workflow Definitions

Each definition stores:

- Key and version.
- Business type.
- Steps with approver resolver, conditions, SLA, escalation.
- Required permissions.
- Notification templates.
- Effective dates.
- Status.

Condition examples:

- Offer CTC above threshold requires finance approval.
- Payroll run requires payroll approver.
- Settlement requires finance and HR.
- Leave above N days requires department head.

## 12. Notifications

- Workflow created/assigned.
- Reminder and escalation.
- Approved/rejected.
- Document generated/sent/signed.
- Payroll validated/approved/processed/paid.
- Compliance due/overdue.
- Exit clearance pending.

Every notification is stored and auditable. Email is sent through the outbox.

## 13. Audit

Every transition records:

- Actor, tenant, role, scope.
- From/to state.
- Timestamp.
- Request ID, IP, user agent.
- Reason/remarks.
- Relevant before/after (redacted).
- Idempotency key where used.
