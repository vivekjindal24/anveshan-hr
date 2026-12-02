#!/usr/bin/env bash
set -euo pipefail
umask 077

cd "$(dirname "$0")/.."
set -a
. ./.env
set +a

: "${POSTGRES_DB:?POSTGRES_DB is required}"
: "${POSTGRES_USER:?POSTGRES_USER is required}"
: "${KEYCLOAK_DB:?KEYCLOAK_DB is required}"
: "${KEYCLOAK_DB_USER:?KEYCLOAK_DB_USER is required}"
: "${RESTIC_REPOSITORY:?RESTIC_REPOSITORY must be configured in .env}"
: "${RESTIC_PASSWORD_FILE:?RESTIC_PASSWORD_FILE must be configured in .env}"
: "${BACKUP_STAGING_PATH:?BACKUP_STAGING_PATH must be configured in .env}"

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

mkdir -p "$BACKUP_STAGING_PATH"
stage_dir=$(mktemp -d "$BACKUP_STAGING_PATH/hrms-backup.XXXXXX")
cleanup() {
  rm -f -- "$stage_dir/hrms.dump" "$stage_dir/keycloak.dump"
  rmdir -- "$stage_dir"
}
trap cleanup EXIT
chmod 700 "$stage_dir"

docker compose exec -T postgres \
  pg_dump --username="$POSTGRES_USER" --dbname="$POSTGRES_DB" --format=custom \
  > "$stage_dir/hrms.dump"
docker compose exec -T keycloak-db \
  pg_dump --username="$KEYCLOAK_DB_USER" --dbname="$KEYCLOAK_DB" --format=custom \
  > "$stage_dir/keycloak.dump"

docker compose --profile backup run --rm --no-deps backup \
  backup --host "${BACKUP_HOST:-$(hostname)}" --tag hrms \
  /staging /data/files /config

printf 'HRMS encrypted offsite backup completed at %s\n' "$(date -u '+%Y-%m-%dT%H:%M:%SZ')"
