# Operations

Status: Approved v1.0
Date: 2026-11-24

## 1. Hosting

- Self-hosted single server initially; Ubuntu 24.04 LTS assumed.
- Docker Engine + Docker Compose.
- Caddy for TLS and reverse proxy.
- Data residency: India.
- No managed SaaS dependency required for v1.

Baseline server:

- 16 vCPU
- 64 GB RAM
- 1 TB NVMe
- Separate encrypted volumes for PostgreSQL, files, backups
- Static IP and DNS control
- Reliable power/network; UPS recommended

Adjust after load test. If the host is smaller, reduce concurrency targets and split PostgreSQL to a second host first.

## 2. Compose Services

| Service | Exposure | Purpose |
| --- | --- | --- |
| caddy | 80/443 | TLS, SPA, reverse proxy, rate limits |
| app | internal | Spring BFF/API |
| worker | internal | Outbox, email, PDF, batch, schedules |
| postgres | internal | Source of truth, RLS |
| keycloak | internal | OIDC identity |
| postfix | mail ports | Transactional email |
| clamav | internal | Document malware scanning; AMD64 image (emulated on ARM64); reserve 4 GB RAM |
| backup | internal | pgBackRest/restic jobs |
| prometheus | internal | Metrics |
| grafana/loki | internal | Dashboards/logs, license review |

Networks:

- `edge`: Caddy and required public services.
- `internal`: app, worker, postgres, keycloak, mail, backup, monitoring.
- Only Caddy and mail ports are published.
- `scripts/dev-up.sh` enables the Compose `security` profile for ClamAV and rebuilds app, worker, Caddy, and ClamAV without restarting the bootstrapped databases; production document generation requires a reachable scanner.
- Alpine-based services are built from upstream images through derived Dockerfiles under `docker/*-patched`, which apply current repository security updates. The Postgres image also rebuilds `gosu` from pinned upstream source with a patched Go toolchain; Caddy is rebuilt from its pinned release with patched `golang.org/x/net`. Before a release, refresh packages and rebuild images with `docker compose --profile security --profile backup build --pull --no-cache postgres keycloak-db mailpit clamav backup caddy`.

## 3. Hardening

- SSH key-only; root login disabled; restricted source IPs where possible.
- UFW/iptables; fail2ban or CrowdSec.
- Unattended security upgrades.
- Docker daemon restricted; non-root containers.
- Read-only root filesystems where practical.
- No secrets in images, compose files, or repo.
- Docker secrets or protected env files with restricted permissions.
- Time synchronization.
- Auditd or equivalent host audit.
- Regular OS/container patching.

## 4. Secrets

- Keycloak admin, database, SMTP, encryption keys, backup keys.
- Stored in Docker secrets or a protected secrets directory outside git.
- Rotation procedure documented.
- App fails closed if required secrets are missing.
- No default credentials in production.
- Initial admin bootstrap is one-time and rotated immediately.

## 5. TLS and DNS

- Caddy automatic certificates.
- HSTS after validation.
- SPF, DKIM, DMARC, PTR for mail.
- Separate hostnames for app and mail if possible.
- Certificate expiry monitoring.
- DNS changes recorded.

## 6. Backups

### PostgreSQL

- pgBackRest full weekly, differential daily, WAL archiving.
- Encrypted repository.
- Offsite copy to a second controlled location.
- Restore to a separate instance for drills.

### Files

- restic encrypted backups of document/object storage.
- Consistent snapshot or quiesce during backup.
- Offsite copy.

### Configuration

- Encrypted backup of compose files, Caddy, Keycloak realm, Postfix, monitoring configs.
- Secrets backed up separately with stricter access.

### Retention

- Daily 35 days.
- Monthly 12 months.
- Yearly per policy.
- Legal hold extends.

### Drills

- Quarterly restore drill.
- Record RPO/RTO actuals.
- Fix failures before next gate.

## 7. Disaster Recovery

1. Declare incident and freeze changes.
2. Provision replacement host or restore existing.
3. Restore PostgreSQL to target time.
4. Restore files and configuration.
5. Start services and validate health.
6. Verify data integrity and audit continuity.
7. Rotate credentials if compromise suspected.
8. Communicate status and conduct postmortem.

Targets: RPO 15 minutes, RTO 4 hours for v1.

## 8. Monitoring and Alerting

Metrics:

- HTTP request rate, latency, error rate.
- JVM heap/GC/threads.
- DB connections, slow queries, replication lag if added.
- Outbox lag and dead-letter count.
- Payroll job duration/failures.
- Mail queue, bounces, failures.
- Disk, inode, CPU, memory.
- Certificate expiry.
- Backup success and age.
- Keycloak login failures.

Alerts:

- Payroll job failure or stall.
- Backup failure or stale backup.
- High 5xx rate.
- Outbox lag above threshold.
- Mail delivery failure spike.
- Disk above 80%.
- Certificate expiring within 14 days.
- Unusual privileged access or break-glass use.

## 9. Logging

- JSON structured logs to stdout.
- Include timestamp, level, service, request ID, trace ID, tenant ID, actor ID.
- Redact PII, secrets, tokens, bank data, and document content.
- Central retention 90 days unless incident hold.
- Audit log is separate, append-only, retained 8+ years.

## 10. Release Process

1. Merge to main after review and green CI.
2. Build immutable image with SBOM and signature.
3. Back up database and files.
4. Run migrations in staging; verify.
5. Deploy staging; smoke and E2E.
6. Schedule production window for risky changes.
7. Back up production.
8. Run forward-only migration.
9. Deploy app/worker.
10. Smoke test; monitor.
11. Roll back image if needed; forward-fix migration if schema changed.

No direct manual production database edits except documented break-glass with audit.

## 11. Rollback

- Keep previous image tagged.
- Migrations are backward-compatible for one release where possible.
- Destructive migrations require backup and maintenance window.
- Feature flags disable new behavior without redeploy.
- Payroll runs are immutable; rollback creates a corrective run, not a data edit.

## 12. Access Management

- Least privilege for host, database, Keycloak, mail, backups.
- Named accounts; no shared admin.
- Quarterly access review.
- Immediate revocation on exit.
- Break-glass access requires reason, time limit, and audit.
- Production access logged and reviewed.

## 13. Runbooks

- `runbooks/backup-restore.md`
- `runbooks/payroll-run.md`
- `runbooks/incident-response.md`
- Add: deployment, key rotation, mail deliverability, database failover, certificate renewal, tenant provisioning.

## 14. Support Model

- Pilot hypercare for two payroll cycles.
- Severity-based response.
- Known issues and workarounds.
- Employee/manager/HR admin guides.
- Payroll and compliance calendars.
- Change advisory for payroll rule updates.

## 15. Capacity and Scaling

Scale in this order:

1. Vertical host upgrade.
2. Move PostgreSQL to a dedicated host.
3. Add read replica for reporting.
4. Partition audit/attendance/outbox.
5. Add worker replicas with ShedLock.
6. Add S3-compatible object storage.
7. Add HA/load balancer.
8. Multi-region only if required.

Do not introduce microservices or Kafka without measured need and an ADR.
