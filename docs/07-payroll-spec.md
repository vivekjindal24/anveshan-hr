# Payroll Specification

Status: Approved v1.0
Date: 2026-11-24
Market: India
Validation: CA sign-off required before production

## 1. Scope

In scope: monthly India payroll for one legal entity, 100k employees, salary structures, attendance/leave inputs, PF, EPS, EDLI, admin charges, VPF, ESI, PT, LWF, TDS, bonus, gratuity, payslips, bank file, statutory returns, full-and-final settlement.

Out of scope: global payroll, expatriate payroll, equity taxation, complex perquisite valuation, gratuity trust accounting, actuarial valuation, multi-currency payroll.

## 2. Principles

- No hardcoded statutory rates. Rules are versioned by financial year, state, and effective date.
- Payroll calculations are deterministic, reproducible, and auditable.
- Locked runs are immutable; corrections use supplemental runs.
- Preparation, approval, and release are separate permissions.
- Every output reconciles to inputs and rule versions.
- CA-reviewed golden cases are required for every rule change.
- Employee data is encrypted and masked; payroll access is restricted.

## 3. Payroll Calendar

- Monthly input cutoff is configurable per legal entity.
- Attendance/leave must be closed before payroll validation.
- Payroll run states: `DRAFT → INPUTS_LOCKED → VALIDATED → PENDING_APPROVAL → APPROVED → PROCESSING → PROCESSED → PAID → CLOSED`.
- Failed runs are retryable from checkpoint without duplicating payslips.
- Supplemental runs handle arrears, corrections, bonus, and settlements without mutating locked runs.

## 4. Salary Components

| Type | Examples | Notes |
| --- | --- | --- |
| Earning | Basic, HRA, special allowance, conveyance, medical, LTA, bonus, incentive, overtime, arrears | Taxability and statutory wage flags configurable |
| Deduction | PF employee, ESI employee, PT, LWF, TDS, loan, advance, canteen, notice recovery | Negative net requires approval |
| Employer contribution | PF employer, EPS, EDLI, admin, ESI employer, gratuity provision | Cost reporting; not always paid via bank file |
| Reimbursement | Telephone, internet, travel, books | Tax treatment configurable; proof controls |

Component flags:

- `taxable`
- `pf_wage`
- `esi_wage`
- `pt_wage`
- `lwf_wage`
- `prorate`
- `include_in_gratuity`
- `include_in_bonus`
- `sequence`
- `rounding`

## 5. Employee Payroll Profile

Required:

- Employment, legal entity, location, state.
- PAN, UAN, ESIC IP, PF/ESI applicability.
- Bank account, IFSC, account type.
- Tax regime and declarations.
- Salary structure and effective-dated compensation.
- Attendance/leave eligibility.
- Payment mode and bank file grouping.

Optional/conditional:

- Aadhaar last 4 and hash; never full Aadhaar unless legally required.
- VPF, NPS, voluntary deductions.
- Loans/advances.
- Previous employer income and TDS.
- Disability/age category for tax.
- LWF/PT state registration mapping.

## 6. Calculation Order

1. Determine pay period, working days, paid days, LOP days, overtime, and arrears.
2. Compute prorated earnings.
3. Sum earnings to gross.
4. Compute PF wages and PF employee/employer contributions.
5. Compute ESI wages and contributions if eligible.
6. Compute professional tax and LWF.
7. Compute taxable salary and projected annual income.
8. Compute TDS, including rebate, surcharge, cess, marginal relief, and true-up.
9. Apply other deductions.
10. Compute net pay.
11. Compute employer contributions and total employer cost.
12. Round per component and reconcile totals.
13. Persist payslip lines, statutory contributions, and rule-version references.

## 7. PF Rules

Configurable:

- Wage ceiling and ceiling applicability.
- PF wage inclusions/exclusions.
- Employee contribution rate.
- Employer contribution split: EPS and EPF.
- EDLI and admin charges.
- VPF.
- International worker rules later.
- Rounding.

Validation:

- UAN required when PF applicable.
- Contribution base cannot be negative.
- Employer and employee totals reconcile.
- ECR output totals match payroll.

## 8. ESI Rules

Configurable:

- Wage ceiling and eligibility.
- Employee and employer rates.
- Contribution period and benefit period.
- Wage inclusions/exclusions.
- Exit/continuation rules.

Validation:

- ESIC IP required when applicable.
- Contribution only when eligible.
- Return output reconciles.

## 9. Professional Tax and LWF

- State-specific slabs, exemptions, and effective dates.
- Employee/employer applicability.
- Monthly/quarterly frequency.
- Registration numbers and state codes.
- Returns and challan evidence.
- No national default; state is mandatory.

## 10. TDS

### Inputs

- Tax regime: new/old.
- Declarations: 80C, 80D, 80CCD, home loan, HRA, LTA, education loan, disability, donations.
- Proofs and approval status.
- Previous employer income and TDS.
- Rent, metro/non-metro, basic/HRA.
- Perquisites, arrears, bonuses.
- Age category for old regime.

### Calculation

- Project annual taxable salary.
- Apply standard deduction.
- Apply exemptions and deductions.
- Apply slabs, rebate, surcharge, cess, marginal relief.
- Subtract YTD TDS; divide by remaining months.
- True-up at year-end.
- Handle arrears and supplemental runs.
- Store rule version and computation snapshot.

### Outputs

- Monthly TDS.
- Form 12BB/12BA data.
- 24Q quarterly return.
- Form 16.
- 26AS/AIS reconciliation report.
- Tax projection and variance report.

## 11. Bonus

- Eligibility and wage ceiling configurable.
- Calculation ceiling and minimum/maximum percentage configurable.
- Proration for eligible days.
- Bonus register and payment evidence.
- Tax treatment per rules.
- CA review.

## 12. Gratuity

- Eligibility: five completed years, subject to legal exceptions.
- Formula: 15/26 × last drawn qualifying salary × completed years, with service rounding.
- Ceiling and tax treatment configurable.
- Payment on exit, settlement, or death/disablement as applicable.
- Register and audit.
- CA review.

## 13. Payroll Inputs

- Attendance: paid days, LOP, overtime.
- Leave: paid leave, encashment, comp-off.
- Arrears: salary revision retro, prior-period correction.
- Bonus/incentive.
- Loans/advances.
- Reimbursements with proofs.
- Notice recovery and F&F.
- Manual adjustments with reason, approval, and audit.

## 14. Run Validation

Block processing when:

- Attendance/leave not closed.
- Employee missing salary structure or statutory profile.
- PF applicable but UAN missing.
- ESI applicable but IP missing.
- Bank details missing for net pay.
- Negative net without approval.
- Duplicate run for same legal entity/month/year and run type.
- Rule set missing or conflicting.
- Payroll input changed after lock.

Warnings:

- Salary below minimum wage.
- Large variance versus previous month.
- Zero net pay.
- New employee without tax regime.
- Exit employee included.

## 15. Outputs

- Payslip PDF and email.
- Bank NEFT/RTGS/UPI file.
- PF ECR.
- ESI return.
- PT/LWF returns.
- TDS 24Q and Form 16.
- Salary register, wage register, bonus register, gratuity register.
- Payroll cost and variance reports.
- General ledger/accounting export.
- Audit evidence package.

## 16. Reconciliation

- Employee-level: earnings − deductions = net; employer cost = gross + employer contributions.
- Run-level: sum of payslips = run totals.
- Bank file: sum of payments = net pay total.
- PF/ESI/TDS returns: totals match payroll and challans.
- Prior month roll-forward: closing balances and YTD match.
- Variance report explains changes above threshold.

## 17. Security and Separation of Duties

- `PAYROLL_PREPARE`, `PAYROLL_APPROVE`, `PAYROLL_RELEASE`, `PAYROLL_VIEW`, `PAYROLL_EXPORT`.
- Payroll admin cannot approve/release their own run.
- Sensitive payroll reads are audited.
- Exports are watermarked and rate-limited.
- Bank files encrypted at rest and access-audited.
- No production payroll data in dev/test.

## 18. Testing

- Unit tests per rule and component.
- Golden cases per FY/state with CA-approved expected outputs.
- Edge cases: mid-month join/exit, LOP, unpaid leave, arrears, bonus, overtime, negative net, PF ceiling, ESI threshold, PT state change, LWF, regime change, previous employer, senior citizen, disability, multiple bank accounts.
- Idempotency and duplicate-run tests.
- 100k load test with checkpoint/restart.
- Two parallel payroll cycles before production.

## 19. Go-Live Gate

- CA signs off rule sets and golden cases.
- Two parallel cycles have zero unexplained variance.
- Bank file and statutory outputs validated.
- Security review complete.
- Payroll runbook and rollback/restore tested.
- Hypercare plan for two cycles.
