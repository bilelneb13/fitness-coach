#!/usr/bin/env bash
# Nightly database backup. Run from cron on the VPS, for example:
#   15 3 * * * /opt/coach/deploy/backup.sh >> /var/log/coach-backup.log 2>&1
#
# Writes a compressed custom-format dump to $BACKUP_DIR and deletes dumps older than $KEEP_DAYS.
# Restore with: ./restore.sh backups/coach-YYYYMMDD-HHMMSS.dump
set -euo pipefail

cd "$(dirname "$0")"
BACKUP_DIR="${BACKUP_DIR:-./backups}"
KEEP_DAYS="${KEEP_DAYS:-14}"
mkdir -p "$BACKUP_DIR"

file="$BACKUP_DIR/coach-$(date -u +%Y%m%d-%H%M%S).dump"
tmp="$file.partial"

docker compose exec -T db pg_dump -U coach -d coach --format=custom --compress=9 > "$tmp"
# A dump smaller than 1 KB means something went wrong; keep the old backups.
if [ "$(stat -c %s "$tmp")" -lt 1024 ]; then
  echo "$(date -u +%FT%TZ) backup looks empty, keeping previous ones" >&2
  rm -f "$tmp"
  exit 1
fi
mv "$tmp" "$file"
chmod 600 "$file"

find "$BACKUP_DIR" -name 'coach-*.dump' -type f -mtime +"$KEEP_DAYS" -delete
echo "$(date -u +%FT%TZ) backup written: $file ($(du -h "$file" | cut -f1))"

# Off-site copy (recommended, the VPS disk is a single point of failure). For example with rclone:
#   rclone copy "$file" remote:coach-backups/
