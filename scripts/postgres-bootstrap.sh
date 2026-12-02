#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
set -a
. ./.env
set +a

: "${APP_DB_USER:?APP_DB_USER is required}"
: "${APP_DB_PASSWORD:?APP_DB_PASSWORD is required}"

for _ in $(seq 1 60); do
  if docker compose exec -T postgres pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB" >/dev/null 2>&1; then
    break
  fi
  sleep 2
done

docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  -v app_user="$APP_DB_USER" -v app_password="$APP_DB_PASSWORD" <<'SQL'
select format('create role %I login password %L nosuperuser nocreatedb nocreaterole', :'app_user', :'app_password')
where not exists (select 1 from pg_roles where rolname = :'app_user') \gexec
select format('alter role %I login password %L nosuperuser nocreatedb nocreaterole', :'app_user', :'app_password') \gexec
select format('grant connect on database %I to %I', current_database(), :'app_user') \gexec
select format('grant usage, create on schema public to %I', :'app_user') \gexec
select format('grant all privileges on all tables in schema public to %I', :'app_user') \gexec
select format('grant all privileges on all sequences in schema public to %I', :'app_user') \gexec
select format('alter default privileges for role %I in schema public grant all on tables to %I', current_user, :'app_user') \gexec
select format('alter default privileges for role %I in schema public grant all on sequences to %I', current_user, :'app_user') \gexec
SQL

echo "Database role ${APP_DB_USER} is configured without superuser or RLS bypass."
