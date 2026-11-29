#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT_DIR="$ROOT/handover/database"
OUT_FILE="$OUT_DIR/carpick-handover.sql"

mkdir -p "$OUT_DIR"
cd "$ROOT"

echo "Exporting database to $OUT_FILE ..."
docker compose exec -T postgres pg_dump -U carpick -d carpick --no-owner --no-acl > "$OUT_FILE"

if [[ ! -s "$OUT_FILE" ]]; then
  echo "Dump file missing or empty. Is postgres running?" >&2
  exit 1
fi

echo "Done. Size: $(wc -c < "$OUT_FILE") bytes"
echo "Include handover/database/carpick-handover.sql in your submission ZIP."