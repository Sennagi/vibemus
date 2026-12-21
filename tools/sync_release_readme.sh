#!/usr/bin/env bash
# 同步 README + 界面截图到 Gitee Release 专用仓库 sennagi/mgaide-release
#
# 用法：
#   bash tools/sync_release_readme.sh                # 有差异才提交
#   bash tools/sync_release_readme.sh "备注"         # 自定义提交备注
#
# 前置：D:/All_Project/Androidapp_Project/mgaide-release 是该仓库的本地克隆（SSH 远程）。

set -euo pipefail

SRC="$(cd "$(dirname "$0")/.." && pwd)"
DST="D:/All_Project/Androidapp_Project/mgaide-release"
NOTES="${1:-}"

if [ ! -d "$DST/.git" ]; then
    echo "✗ 找不到本地克隆 $DST，先 git clone git@gitee.com:sennagi/mgaide-release.git" >&2
    exit 1
fi

cp "$SRC/README.md" "$DST/README.md"
rm -rf "$DST/screenshot"
cp -r "$SRC/screenshot" "$DST/screenshot"

cd "$DST"
if git diff --quiet && [ -z "$(git status --porcelain)" ]; then
    echo "· README 无变化，跳过"
    exit 0
fi
git add -A
if [ -z "$NOTES" ]; then
    NOTES="同步 README 与界面截图（来自源码仓库）"
fi
git commit -q -m "$NOTES"
git push origin master
echo "完成：已推送 https://gitee.com/sennagi/mgaide-release"
