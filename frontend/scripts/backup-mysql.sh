#!/usr/bin/env bash
set -euo pipefail

# 用法：在宿主机 crontab 中配置每日定时备份，例如每天 03:00 执行：
# 0 3 * * * /path/to/frontend/scripts/backup-mysql.sh >> /var/log/inspection-backup.log 2>&1

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${ENV_FILE:-${SCRIPT_DIR}/../.env}"
BACKUP_DIR="${BACKUP_DIR:-/var/backups/inspection-mysql}"
KEEP_DAYS="${KEEP_DAYS:-30}"
CONTAINER_NAME="${MYSQL_CONTAINER:-inspection-mysql}"

if [[ -f "${ENV_FILE}" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "${ENV_FILE}"
  set +a
fi

: "${MYSQL_DATABASE:?请在 .env 或环境变量中设置 MYSQL_DATABASE}"
: "${MYSQL_ROOT_PASSWORD:?请在 .env 或环境变量中设置 MYSQL_ROOT_PASSWORD}"

mkdir -p "${BACKUP_DIR}"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
TARGET_FILE="${BACKUP_DIR}/${MYSQL_DATABASE}_${TIMESTAMP}.sql.gz"

echo "[$(date '+%F %T')] 开始备份数据库 ${MYSQL_DATABASE} -> ${TARGET_FILE}"

docker exec -e MYSQL_PWD="${MYSQL_ROOT_PASSWORD}" "${CONTAINER_NAME}" \
  mysqldump -uroot --single-transaction --routines --triggers --quick "${MYSQL_DATABASE}" \
  | gzip -9 > "${TARGET_FILE}.tmp"

mv "${TARGET_FILE}.tmp" "${TARGET_FILE}"
find "${BACKUP_DIR}" -type f -name "${MYSQL_DATABASE}_*.sql.gz" -mtime "+${KEEP_DAYS}" -delete

echo "[$(date '+%F %T')] 备份完成，已清理超过 ${KEEP_DAYS} 天的旧备份"
