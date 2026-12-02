#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if [ ! -f .env ]; then
  cp .env.example .env
  perl -0pi -e "s/change-me-postgres/$(openssl rand -hex 24)/g" .env
  perl -0pi -e "s/change-me-keycloak-admin/$(openssl rand -hex 24)/g" .env
  perl -0pi -e "s/change-me-keycloak-db/$(openssl rand -hex 24)/g" .env
  perl -0pi -e "s/change-me-keycloak-client/$(openssl rand -hex 24)/g" .env
  perl -0pi -e "s#change-me-32-byte-base64-key#$(openssl rand -base64 32)#g" .env
  perl -0pi -e "s/change-me-app-db/$(openssl rand -hex 24)/g" .env
  echo "Created .env with generated development secrets."
fi

find . -name '._*' -not -path './.git/*' -delete

docker compose up -d postgres keycloak-db keycloak mailpit
./scripts/postgres-bootstrap.sh
./scripts/keycloak-bootstrap.sh

if [ ! -f frontend/dist/index.html ]; then
  if command -v npm >/dev/null 2>&1; then
    (cd frontend && npm ci && npm run build)
  else
    echo "frontend/dist is missing and npm is not available; the UI will not be served." >&2
  fi
fi

if [ "$#" -eq 0 ]; then
  docker compose --profile security build app worker caddy clamav
  docker compose --profile security up -d --no-deps app worker caddy clamav
else
  docker compose --profile security up -d --build "$@"
fi
docker compose ps
