# Runbook: Backup and Restore

Status: Approved v1.0
Date: 2026-11-24
Last updated: 2026-12-03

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

### Provision an AWS S3 repository

The bucket-scoped policy and repository URL below follow [Restic's S3 setup guidance](https://restic.readthedocs.io/en/stable/080_examples.html).

1. In AWS Console, create a dedicated private S3 bucket in the region where backups will be stored. Keep S3 Block Public Access enabled and enable default server-side encryption. Do not reuse a bucket that contains unrelated data.
2. Create a dedicated IAM user for this host and attach a policy like the following, replacing `<BUCKET_NAME>`. The repository prefix is `hrms-prod`; the bucket-level listing permissions are limited to this dedicated bucket.

   ```json
   {
     "Version": "2012-10-17",
     "Statement": [
       {
         "Sid": "ResticBucketMetadata",
         "Effect": "Allow",
         "Action": ["s3:GetBucketLocation", "s3:ListBucket"],
         "Resource": "arn:aws:s3:::<BUCKET_NAME>"
       },
       {
         "Sid": "ResticRepositoryObjects",
         "Effect": "Allow",
         "Action": ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"],
         "Resource": "arn:aws:s3:::<BUCKET_NAME>/hrms-prod/*"
       }
     ]
   }
   ```

   `s3:DeleteObject` is required by the weekly retention/prune job. Do not attach broad administrator or full-S3-access policies. If using another S3-compatible provider, apply equivalent bucket/prefix-scoped permissions and configure the provider's endpoint as documented by that provider.
3. Create a programmatic access key for the dedicated identity. Store it only on the Linux deployment host; do not paste it into chat, commit it, or put it in `.env`.
4. On that host, create protected secret and staging paths:

   ```sh
   sudo install -d -o root -g root -m 0700 /etc/hrms
   sudo install -d -o hrms -g hrms -m 0700 /var/tmp/hrms-backup
   sudo sh -c 'umask 077; openssl rand -base64 48 > /etc/hrms/restic-password'
   sudoedit /etc/hrms/backup-credentials
   sudo chown root:root /etc/hrms/restic-password /etc/hrms/backup-credentials
   sudo chmod 0600 /etc/hrms/restic-password /etc/hrms/backup-credentials
   ```

   Add these lines in the editor, using the access key values and bucket region; never put the values on a command line:

   ```ini
   AWS_ACCESS_KEY_ID=<dedicated-access-key-id>
   AWS_SECRET_ACCESS_KEY=<dedicated-secret-access-key>
   AWS_DEFAULT_REGION=<bucket-region>
   ```

   The password file encrypts Restic data client-side. Keep a separate, protected copy of its password; losing it makes the snapshots unrecoverable.
5. In the deployment `.env`, set the repository location and stable host label:

   ```dotenv
   RESTIC_REPOSITORY=s3:s3.<bucket-region>.amazonaws.com/<BUCKET_NAME>/hrms-prod
   RESTIC_PASSWORD_FILE=/etc/hrms/restic-password
   BACKUP_STAGING_PATH=/var/tmp/hrms-backup
   BACKUP_HOST=hrms-prod
   ```

   Restic's S3 URL form is `s3:s3.<region>.amazonaws.com/<bucket>/<prefix>`. Keep `.env` mode `0600`; it contains deployment secrets unrelated to the backup credentials.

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

After initialization, run and verify a first backup, then perform an isolated restore drill before treating the repository as production-ready. Never restore over the live database during the drill.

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
