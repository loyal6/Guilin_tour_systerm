#!/usr/bin/env sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
unzip -o "$ROOT/project-assets.zip" -d "$ROOT"
echo "项目图片资源已恢复。"
