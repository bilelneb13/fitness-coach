#!/usr/bin/env bash
# Restores a dump made by backup.sh. This REPLACES the current database content.
set -euo pipefail
cd "$(dirname "$0")"
dump="${1:?usage: ./restore.sh backups/coach-YYYYMMDD-HHMMSS.dump}"

read -r -p "This replaces all data in the coach database with $dump. Type 'restore' to continue: " answer
[ "$answer" = "restore" ] || { echo "Cancelled"; exit 1; }

docker compose stop app
docker compose exec -T db pg_restore -U coach -d coach --clean --if-exists --no-owner < "$dump"
docker compose start app
echo "Restored $dump"
