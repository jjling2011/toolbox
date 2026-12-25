#!/usr/bin/env bash
set -euo pipefail

ASSETS_DIR="app/src/main/assets"
DB_DIR="db"
DB_FILE="${ASSETS_DIR}/dict.db"
ZIP_FILE="${DB_DIR}/dict.zip"

if [ -f "$DB_FILE" ]; then
    echo "已存在 ${DB_FILE}，跳过解压。"
    exit 0
fi

if [ ! -f "$ZIP_FILE" ]; then
    echo "错误：找不到 ${ZIP_FILE}，无法生成 ${DB_FILE}。" >&2
    exit 1
fi

if ! command -v unzip >/dev/null 2>&1; then
    echo "错误：系统中未安装 unzip 命令，请先安装后再运行。" >&2
    exit 1
fi

mkdir -p "$ASSETS_DIR"

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

unzip -q "$ZIP_FILE" -d "$TMP_DIR"

if [ -f "${TMP_DIR}/dict.db" ]; then
    EXTRACTED_DB="${TMP_DIR}/dict.db"
else
    EXTRACTED_DB="$(find "$TMP_DIR" -type f | head -n 1)"
fi

if [ -z "${EXTRACTED_DB:-}" ] || [ ! -f "$EXTRACTED_DB" ]; then
    echo "错误：${ZIP_FILE} 中未找到可提取的文件。" >&2
    exit 1
fi

mv "$EXTRACTED_DB" "$DB_FILE"
echo "已成功从 ${ZIP_FILE} 解压生成 ${DB_FILE}。"