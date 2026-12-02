# Runbook: Monthly Payroll

Status: Approved v1.0
Date: 2026-11-24

## Roles

- Payroll Admin: prepare and validate.
- Payroll Approver: review, approve, release.
- Finance: bank file and payment confirmation.
- CA/Compliance: statutory review and filing.

Separation of duties is mandatory.

## Pre-Run Checklist

- Attendance and leave closed for the period.
- New joiners, exits, transfers, and salary revisions processed.
- Statutory profiles complete: PAN, UAN, ESIC IP, bank, state.
- Tax declarations/proofs approved and locked.
- Loans/advances, arrears, bonus, and reimbursements entered.
- Previous payroll reconciled.
- Rule set version verified for FY/state.
- Backup completed.

## Run Procedure

1. Create payroll run for legal entity/month/year.
2. Validate inputs; resolve all blocking errors.
3. Review warnings and variance report.
4. Lock inputs.
5. Recalculate preview.
6. Approve as Payroll Approver.
7. Process in batches; monitor job.
8. Verify employee count and totals.
9. Review sample payslips and exceptions.
10. Generate bank file; approve.
11. Release payslips and emails.
12. Finance pays and records evidence.
13. File statutory returns; record acknowledgements.
14. Close run.

## Exception Handling

- Duplicate run: stop; use supplemental run.
- Negative net: require approval and recovery plan.
- Failed batch: resume from checkpoint; do not create a second run.
- Wrong rule set: stop, correct rule set, create new run version, document.
- Bank rejection: correct bank data, regenerate file, re-approve.

## Post-Run Checklist

- Payroll totals reconcile to bank file.
- PF/ESI/PT/LWF/TDS outputs reconcile.
- Payslips delivered; failures retried.
- Compliance calendar updated.
- Audit evidence archived.
- Variance explanations recorded.

## Emergency

If a wrong payment occurs:

1. Freeze further processing.
2. Notify payroll approver, finance, and HR lead.
3. Preserve audit evidence.
4. Calculate recovery/adjustment.
5. Use a supplemental run; never edit locked payroll.
6. Document incident and corrective action.
