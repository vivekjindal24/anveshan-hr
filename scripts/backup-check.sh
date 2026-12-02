#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
set -a
. ./.env
set +a

: "${RESTIC_REPOSITORY:?RESTIC_REPOSITORY must be configured in .env}"
: "${RESTIC_PASSWORD_FILE:?RESTIC_PASSWORD_FILE must be configured in .env}"

case "$RESTIC_REPOSITORY" in
  s3:*) ;;
  *)
    echo "RESTIC_REPOSITORY must identify an offsite S3-compatible Restic repository." >&2
    exit 1
    ;;
esac

if [[ "$RESTIC_REPOSITORY" == *REPLACE_* ]]; then
  echo "Replace the RESTIC_REPOSITORY placeholder with an offsite repository." >&2
  exit 1
fi

if [ ! -r "$RESTIC_PASSWORD_FILE" ]; then
  echo "Restic password file is missing or unreadable: ${RESTIC_PASSWORD_FILE}" >&2
  exit 1
fi

docker compose --profile backup run --rm --no-deps backup \
  forget --host "${BACKUP_HOST:-$(hostname)}" --tag hrms \
  --keep-daily 35 --keep-monthly 12 --keep-yearly 8 --prune
docker compose --profile backup run --rm --no-deps backup check --read-data-subset=1/10
docker compose --profile backup run --rm --no-deps backup snapshots --tag hrms
