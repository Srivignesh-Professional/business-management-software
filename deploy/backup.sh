#!/usr/bin/env bash
# Nightly: crontab -e ->  15 2 * * * /opt/bms/backup.sh
set -euo pipefail
f="/var/backups/bms-$(date +%F).sql.gz"
pg_dump --no-owner -U bms bms | gzip > "$f"
rclone copyto "$f" "${BACKUP_REMOTE:?set BACKUP_REMOTE, e.g. s3:bucket/bms}/$(basename "$f")"
find /var/backups -name 'bms-*.sql.gz' -mtime +7 -delete
