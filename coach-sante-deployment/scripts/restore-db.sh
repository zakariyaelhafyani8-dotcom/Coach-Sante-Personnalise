#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if [[ $# -ne 1 ]]; then
    echo "Usage: $0 <backup.sql.gz>" >&2
    exit 2
fi

if [[ ! -f .env ]]; then
    echo "Missing .env file (copy .env.example first)" >&2
    exit 2
fi

backup=$1
if [[ ! -f "$backup" ]]; then
    echo "Backup not found: $backup" >&2
    exit 2
fi

set -a
. ./.env
set +a

echo "Restoring $backup into database '$POSTGRES_DB'..."
gunzip -c "$backup" | docker compose exec -T postgres \
    psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"
echo "Restore finished."
