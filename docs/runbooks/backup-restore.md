# Runbook: Backup and Restore

Status: Approved v1.0
Date: 2026-11-24

## Scope

PostgreSQL, document storage, configuration, secrets, and Keycloak.

## Backup Schedule

- Interim automation: encrypted Restic snapshots of custom-format dumps for both PostgreSQL databases, document storage, and non-secret deployment configuration every 15 minutes.
- Retention cleanup and a partial repository data check: weekly.
- Target production design: pgBackRest weekly full, daily differential, and continuous WAL archiving; Restic snapshots alone do not provide point-in-time recovery.
- Secrets: separate encrypted backup with restricted access.
- Offsite copy: required.
- Retention: 35 daily, 12 monthly, yearly per policy.

## Automated Restic Setup

The Compose `backup` profile and `scripts/backup.sh` provide the interim encrypted offsite backup. The script stages PostgreSQL and Keycloak database dumps in a mode-0700 temporary directory, snapshots those dumps together with the HRMS document volume and deployment configuration, and removes the temporary dumps on exit. `.env`, the Restic password, and cloud credentials are not included in the snapshot.

Production setup:

1. Configure `RESTIC_REPOSITORY` in the protected deployment `.env` using an offsite S3-compatible repository. Do not use the example placeholder or a local filesystem path.
2. Provision a strong Restic password at the path set by `RESTIC_PASSWORD_FILE` (default `/etc/hrms/restic-password`), with read access limited to the backup operator.
3. Store `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, and `AWS_DEFAULT_REGION` in `/etc/hrms/backup-credentials`, owned by root and mode `0600`. Use a bucket-scoped identity with only the required repository access.
4. Ensure the deployment checkout is at `/opt/hrms`, owned by the `hrms` service user, and that this user can use Docker Compose.
5. Initialize the repository once, after verifying the target:

   ```sh
   set -a
   . ./.env
   . /etc/hrms/backup-credentials
   set +a
   docker compose --profile backup run --rm --no-deps backup init
   ```

6. Install `scripts/hrms-backup.service`, `scripts/hrms-backup.timer`, `scripts/hrms-backup-check.service`, and `scripts/hrms-backup-check.timer` into `/etc/systemd/system/`. Reload systemd and enable both timers:

   ```sh
   sudo systemctl daemon-reload
   sudo systemctl enable --now hrms-backup.timer hrms-backup-check.timer
   ```

The backup timer starts a run every 15 minutes. The weekly verification unit applies the 35-day, 12-month, and 8-year retention policy, prunes expired snapshots, and checks one tenth of repository data. The 8-year setting is a conservative operational default; confirm it against the organization’s approved retention policy before production use.

This interim automation creates logical database recovery points, not continuous WAL/PITR backups. The 15-minute RPO is not proven until scheduled runs and an isolated restore drill complete within target; deploy pgBackRest for the documented final production design.

## Verification

Daily:

- Check backup job exit code.
- Check repository age and size.
- Alert on failure or stale backup.
- Inspect `systemctl status hrms-backup.timer` and `journalctl -u hrms-backup.service`.

Weekly:

- List snapshots.
- Verify checksum.
- Confirm offsite copy.
- Inspect `systemctl status hrms-backup-check.timer` and `journalctl -u hrms-backup-check.service`.

Quarterly:

- Full restore to isolated environment.
- Validate row counts, payroll totals, document hashes.
- Record RPO/RTO actuals.

## Restore Procedure

1. Declare restore incident and freeze writes.
2. Identify target recovery time.
3. Provision isolated restore host if production is compromised.
4. Restore PostgreSQL with pgBackRest to target time.
5. Restore file storage with restic.
6. Restore configuration and secrets.
7. Start services with external access disabled.
8. Validate:
   - Flyway history.
   - Tenant/legal entity counts.
   - Employee/payroll counts.
   - Latest payroll totals.
   - Document hash spot checks.
   - Audit log continuity.
9. Rotate credentials if compromise is suspected.
10. Enable access and monitor.
11. Record evidence and postmortem.

## Rollback

If restore validation fails:

- Keep the restored instance isolated.
- Retry to a different recovery point.
- Do not overwrite the only backup.
- Escalate to the incident commander.

## Evidence

- Backup job logs.
- Restore logs.
- Validation queries and outputs.
- RPO/RTO measurement.
- Sign-off by operator and reviewer.
