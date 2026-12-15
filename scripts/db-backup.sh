#!/usr/bin/env bash
set -euo pipefail

ACTION="${1:-backup}"
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
BACKUP_DIR="./backups"
mkdir -p "$BACKUP_DIR"

if [ "$ACTION" = "backup" ]; then
    echo "Creating PostgreSQL snapshot to $BACKUP_DIR/cbs_backup_$TIMESTAMP.sql.gz..."
    docker exec -t cbs-postgres pg_dump -U cbs_user atm_core_banking | gzip > "$BACKUP_DIR/cbs_backup_$TIMESTAMP.sql.gz" || echo "Note: Run with active cbs-postgres container"
    echo "Backup script completed."
elif [ "$ACTION" = "restore" ]; then
    TARGET_FILE="${2:-}"
    if [ -z "$TARGET_FILE" ] || [ ! -f "$TARGET_FILE" ]; then
        echo "Usage: ./scripts/db-backup.sh restore <backup_file.sql.gz>"
        exit 1
    fi
    echo "Restoring database from $TARGET_FILE..."
    gunzip -c "$TARGET_FILE" | docker exec -i cbs-postgres psql -U cbs_user -d atm_core_banking
    echo "Database restore complete."
fi
