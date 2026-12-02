# India Compliance

Status: Approved v1.0
Date: 2026-11-24
Scope: India-only v1

This document defines product requirements and evidence. It is not legal advice. A labour lawyer and CA must validate rules, documents, and filings before production.

## 1. Regulatory Map

| Area | Instrument | Product Impact |
| --- | --- | --- |
| Personal data | Digital Personal Data Protection Act, 2023 and rules | Notice, consent, purpose, retention, DSR, breach, processor register |
| Wages | Code on Wages, 2019 and applicable rules | Wage definition, minimum wages, payment, bonus, equal remuneration |
| Industrial relations | Industrial Relations Code, 2020 | Standing orders, notices, registers, retrenchment where applicable |
| Social security | Code on Social Security, 2020 | PF, ESI, gratuity, maternity, records |
| OSH | Occupational Safety, Health and Working Conditions Code, 2020 | Working hours, records, welfare |
| PF | EPF and MP Act, 1952; EPF Scheme; EPS; EDLI | UAN, contributions, ECR, records |
| ESI | ESI Act, 1948 | IP registration, contributions, returns |
| Professional tax | State legislation | State registration, slabs, returns |
| LWF | State labour welfare fund legislation | State registration, contributions |
| Income tax | Income-tax Act, 1961; Finance Act | TDS, 24Q, Form 16, 26AS/AIS |
| Gratuity | Payment of Gratuity Act, 1972 | Eligibility, calculation, ceiling, records |
| Bonus | Payment of Bonus Act, 1965 | Eligibility, calculation, registers |
| Maternity | Maternity Benefit Act, 1961 | Leave, benefits, records |
| POSH | Sexual Harassment of Women at Workplace Act, 2013 | Policy, acknowledgment, confidential cases |
| E-sign | Information Technology Act, 2000 | Consent, audit trail, legal review |
| Establishments | State Shops and Establishments Acts | Hours, leave, registers, holidays |

Implementation status of the four labour codes and state rules must be verified at build time. Rules are versioned by financial year and state; no hardcoded rates.

## 2. DPDP Act 2023 Readiness

### Notice and Consent

- Provide clear notice of data collected, purpose, retention, and rights.
- Record consent where consent is the basis; employment-related processing may rely on legitimate uses, but legal review is required.
- Separate optional consent for non-essential processing.
- Capture candidate consent before recruitment processing.

### Data Minimization

- Collect only data needed for employment, payroll, statutory compliance, and safety.
- Do not store full Aadhaar unless legally required; store last 4 digits plus hash/encrypted value only when necessary.
- Mask PAN, bank account, and statutory IDs in UI and exports by default.
- Restrict medical, POSH, and disciplinary data to need-to-know roles.

### Data Principal Rights

- Access, correction, and erasure requests with identity verification.
- Grievance officer and response workflow.
- Retention/legal hold checks before erasure.
- Audit every DSR action.

### Breach Response

- Detection, containment, impact assessment, notification decision, and evidence.
- Maintain incident register and communication templates.
- Notify the Data Protection Board and affected persons as required.

### Processor Management

- Maintain processor register: SMTP, hosting, backup, monitoring, e-sign, background verification.
- Contracts include purpose limitation, security, breach notice, deletion, and audit rights.
- Subprocessor changes reviewed.

### Cross-Border

- Prefer India data residency.
- Document any cross-border transfer and legal basis.
- Backups and support access must comply with the chosen residency policy.

## 3. Payroll Statutory Scope

### Provident Fund

- UAN, PF applicability, employee/employer contributions, EPS, EDLI, admin charges, VPF.
- Wage ceiling and inclusion/exclusion rules configurable.
- Monthly ECR generation and challan evidence.
- Form 11 and nomination records.
- International workers later.

### ESI

- ESIC IP registration, eligibility, employee/employer contributions.
- Wage ceiling and contribution periods configurable.
- Monthly return and challan evidence.
- Form 2/records.

### Professional Tax

- State registration, employee/employer applicability, slabs, exemptions.
- Monthly/quarterly return and challan.
- State-specific effective dates.

### Labour Welfare Fund

- State applicability, employee/employer contributions, frequency.
- Returns and evidence.

### TDS

- Section 192 salary TDS.
- New regime default and old regime option as per current law.
- Standard deduction, 87A rebate, surcharge, cess, marginal relief.
- HRA, home loan, 80C, 80D, 80CCD, LTA, previous employer, arrears, perquisites.
- Form 12BB, 12BA, 24Q, Form 16, 26AS/AIS reconciliation.
- Quarterly return and correction handling.

### Bonus and Gratuity

- Bonus eligibility, wage ceiling, calculation ceiling, minimum/maximum percentage.
- Gratuity eligibility, 15/26 formula, service rounding, ceiling, tax treatment.
- Registers and settlement evidence.

### Minimum Wages and Wage Definition

- State/skill/zone minimum wages.
- Wage definition and inclusions under applicable labour codes.
- Configurable rule sets with CA review.
- Alerts when an employee's wage falls below the configured minimum.

## 4. Employment Records

Maintain and export:

- Employee master and job history.
- Wage register.
- Muster roll and attendance register.
- Leave register.
- Bonus register.
- Gratuity register.
- PF/ESI records.
- TDS and salary records.
- Contract and document records.
- POSH policy acknowledgments and confidential case register.

Records are retained per statutory retention and legal hold. Digital records must be legible, retrievable, and auditable.

## 5. POSH

- Publish policy and display contact details.
- Capture employee acknowledgment.
- Provide confidential complaint intake and case management to authorized roles.
- Separate permissions and audit; no general HR access.
- Annual report data where required.
- Legal review before enabling case management.

## 6. E-sign and Documents

- Internal click/OTP e-sign is for internal acknowledgments and offer acceptance; legal validity must be reviewed.
- Aadhaar eSign requires a licensed ASP and is out of scope.
- DSC/token signing can be added later.
- Store consent text, OTP verification evidence, IP, user agent, timestamp, document hash, and audit trail.
- Use clear signature blocks and versioned templates.
- Retain executed documents per policy.

## 7. Compliance Calendar

| Compliance | Period | Owner | Evidence |
| --- | --- | --- | --- |
| PF ECR | Monthly | Payroll | ECR file, challan, acknowledgement |
| ESI | Monthly | Payroll | Return, challan, acknowledgement |
| PT | Monthly/quarterly by state | Payroll | Return, challan |
| LWF | State frequency | Payroll | Return, receipt |
| TDS 24Q | Quarterly | Payroll/Finance | Return, acknowledgement |
| Form 16 | Annual | Payroll | Generated and issued evidence |
| Bonus | Annual | HR/Finance | Register, payment evidence |
| Gratuity | On exit | HR/Finance | Settlement, approval |
| POSH annual report | Annual | Compliance | Report and acknowledgement |
| Labour welfare returns | As applicable | Compliance | Filing evidence |

Due dates are configurable by state and financial year. The system must not assume a single national date.

## 8. Data Retention

- Payroll, tax, PF, ESI, and statutory records: 8+ years or applicable law.
- Employee records: employment duration plus statutory retention.
- Candidate records: defined recruitment retention and consent.
- POSH records: confidential, legal-hold controlled.
- Audit logs: 8+ years.
- Backups: encrypted, retention policy, secure deletion.

## 9. Required Reviews

- CA review of payroll rules, TDS, PF/ESI/PT/LWF, bonus, gratuity, and returns.
- Labour lawyer review of employment documents, policies, working hours, leave, POSH, and termination.
- DPDP review of notice, consent, retention, DSR, processors, and breach process.
- Legal review of e-sign validity and record retention.
- Annual review of statutory rule sets and document templates.
