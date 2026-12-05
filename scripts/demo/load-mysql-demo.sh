#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
project_dir="$(cd "${script_dir}/../.." && pwd)"
cd "${project_dir}"

if ! docker compose ps --status running mysql | grep -q mysql; then
  echo "MySQL container is not running. Start it with: docker compose up -d mysql"
  exit 1
fi

flyway_version="$(docker compose exec -T mysql sh -lc 'mysql -N -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE" -e "SELECT COALESCE(MAX(CAST(version AS UNSIGNED)),0) FROM flyway_schema_history WHERE success=1"' 2>/dev/null || true)"
if [[ -z "${flyway_version}" || "${flyway_version}" -lt 15 ]]; then
  echo "Database must be migrated through Flyway V15 before loading demo data (current: ${flyway_version:-unknown})."
  exit 1
fi

docker compose exec -T mysql sh -lc 'mysql --default-character-set=utf8mb4 -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' < "${script_dir}/mysql-demo-data.sql"
docker compose exec -T mysql sh -lc 'mysql --table --default-character-set=utf8mb4 -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' < "${script_dir}/mysql-demo-verify.sql"
echo "Demo dataset loaded. Restart the backend to generate signed QR codes for issued tickets."
