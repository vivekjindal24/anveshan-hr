# Payroll Golden Cases

Status: Template; CA approval required
Date: 2026-11-24

Each case is a versioned fixture with inputs and expected outputs. A rule change requires a new case version and CA sign-off.

## Case Schema

```yaml
case_id: PF-001
financial_year: 2026-27
state: KA
regime: NEW
description: Basic PF case below ceiling
employee:
  date_of_joining: 2026-04-01
  date_of_exit: null
  pf_applicable: true
  esi_applicable: false
  pt_state: KA
  lwf_state: KA
  tax_regime: NEW
salary:
  basic: 20000
  hra: 8000
  special_allowance: 12000
attendance:
  working_days: 30
  paid_days: 30
  lop_days: 0
  overtime_minutes: 0
declarations: {}
expected:
  gross: 40000
  pf_employee: 1800
  pf_employer: 1800
  eps: 1250
  epf: 550
  edli: 75
  pf_admin: 75
  esi_employee: 0
  esi_employer: 0
  pt: 200
  lwf_employee: 20
  lwf_employer: 40
  tds: 0
  total_deductions: 2020
  net: 37980
  employer_cost: 41995
rule_version: KA-2026.1
reviewed_by: CA_NAME
reviewed_on: YYYY-MM-DD
```

## Required Cases

### PF

- PF-001: below ceiling, full month.
- PF-002: above ceiling, restricted PF wages.
- PF-003: mid-month join.
- PF-004: LOP days.
- PF-005: VPF.
- PF-006: employer EPS/EPF split at ceiling.

### ESI

- ESI-001: eligible, full month.
- ESI-002: above ceiling.
- ESI-003: mid-month join/exit.
- ESI-004: contribution period boundary.

### Professional Tax and LWF

- PT-001: state slab boundary.
- PT-002: mid-month join.
- PT-003: state change.
- LWF-001: employee/employer contribution.
- LWF-002: state not applicable.

### TDS

- TDS-001: new regime, no declarations.
- TDS-002: old regime with 80C/80D.
- TDS-003: HRA exemption.
- TDS-004: home loan interest.
- TDS-005: previous employer income/TDS.
- TDS-006: bonus/arrears.
- TDS-007: rebate and marginal relief.
- TDS-008: surcharge and cess.
- TDS-009: regime change mid-year.
- TDS-010: senior citizen.

### Bonus and Gratuity

- BON-001: eligible, full year.
- BON-002: mid-year join.
- BON-003: wage ceiling boundary.
- GRA-001: five completed years.
- GRA-002: service rounding.
- GRA-003: ceiling.
- GRA-004: not eligible.

### Offboarding

- FNF-001: leave encashment only.
- FNF-002: gratuity plus leave.
- FNF-003: notice recovery.
- FNF-004: negative net.
- FNF-005: loan recovery.

## Golden Test Rules

- No expected value may be copied from the system under test without independent calculation.
- CA signs the case sheet and rule version.
- Tests fail on any difference unless a versioned tolerance is approved for rounding.
- Every production defect in payroll adds a regression case.
- Parallel run variance must be zero or explained in writing.
