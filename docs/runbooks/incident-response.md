# Runbook: Incident Response

Status: Approved v1.0
Date: 2026-11-24

## Severity

| Severity | Examples |
| --- | --- |
| SEV-1 | Data breach, payroll corruption, full outage, ransomware |
| SEV-2 | Major workflow down, privilege escalation, widespread mail failure |
| SEV-3 | Limited feature failure with workaround |
| SEV-4 | Minor issue |

## Response Steps

1. **Detect and declare**
   - Assign incident commander.
   - Open incident channel and timeline.
   - Classify severity.

2. **Contain**
   - Revoke sessions and disable compromised accounts.
   - Isolate host/container if needed.
   - Block malicious IPs.
   - Stop affected jobs.
   - Preserve logs and snapshots.

3. **Assess**
   - Determine data, payroll, tenant, and compliance impact.
   - Identify root cause hypothesis.
   - Decide notification obligations with legal.

4. **Eradicate and recover**
   - Patch or rotate credentials.
   - Restore from known-good backup if needed.
   - Validate integrity and audit continuity.
   - Monitor closely.

5. **Notify**
   - Follow DPDP/legal/contractual requirements.
   - Use approved communication templates.
   - Do not speculate publicly.

6. **Postmortem**
   - Within 5 business days for SEV-1/2.
   - Blameless; focus on controls.
   - Assign corrective actions and owners.
   - Update threat model, tests, runbooks.

## Evidence

- Timeline.
- Logs and audit extracts.
- Affected records/tenants.
- Actions taken.
- Notification decisions.
- Corrective actions.

## Contacts

Fill before go-live:

- Incident commander:
- Security lead:
- Payroll lead:
- Legal/DPDP:
- Infrastructure:
- Communications:
