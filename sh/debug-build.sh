#!/usr/bin/env bash
set -euo pipefail

#!/usr/bin/env bash
set -euo pipefail

UNZIP_SCRIPT="./sh/unzip.sh"

if [ ! -f "$UNZIP_SCRIPT" ]; then
    echo "错误：找不到 ${UNZIP_SCRIPT}" >&2
    exit 1
fi

bash "$UNZIP_SCRIPT"

./gradlew assembleDebug

echo ""
echo "asset:"
echo "app/build/outputs/apk/debug/toolbox.apk"
