#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if [[ ! -f .env ]]; then
    echo "Missing .env file (copy .env.example first)" >&2
    exit 2
fi

set -a
. ./.env
set +a

mkdir -p backups
stamp=$(date +%Y%m%d-%H%M%S)
output="backups/coach_sante-${stamp}.sql.gz"

docker compose exec -T postgres \
    pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" | gzip > "$output"

echo "Backup created: $output"
