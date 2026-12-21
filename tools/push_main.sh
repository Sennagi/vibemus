#!/usr/bin/env bash
# 把 dev 合并进 main 并推送 —— **唯一会触发 GitHub Actions 的操作**（约 9 分钟）。
#
# ⚠️ 2026-12-09 用户铁律：**只有用户明确下令时才能跑本脚本**。
#    不许自行调用。日常一律走 tools/push_backup.sh（推 dev，零额度）。
#
# 用法：
#   bash tools/push_main.sh            # 需要手动输入 yes 确认
#
# 做什么：
#   1. 切到 main、把 dev 合进来（--no-ff，保留一条合并记录）
#   2. 推 GitHub main → 触发一次 CI
#   3. 推 Gitee main（免费，不跑 CI）
#   4. 切回 dev，继续日常开发
#
# 不做：构建、打 tag、发 Release —— 那些也要用户下令，走
# publish_release.sh / publish_gitee_release.sh。

set -euo pipefail

cd "$(dirname "$0")/.."
ORIGIN_BRANCH=$(git rev-parse --abbrev-ref HEAD)

if [ "$ORIGIN_BRANCH" = "main" ]; then
    echo "✗ 当前就在 main 上。请先在 dev 上完成开发与验收。" >&2
    exit 1
fi

if [ -n "$(git status --porcelain)" ]; then
    echo "✗ 工作区不干净，先跑 bash tools/push_backup.sh 备份。" >&2
    exit 1
fi

# ── 确认闸：这一步会花掉约 9 分钟额度，必须是有意为之 ──
echo "即将把 $ORIGIN_BRANCH 合并进 main 并推送。"
echo "这会触发一次 GitHub Actions（约 9 分钟额度）。"
printf "确认？输入 yes 继续："
read -r ANSWER
if [ "$ANSWER" != "yes" ]; then
    echo "已取消。"
    exit 1
fi

echo "· 把 $ORIGIN_BRANCH 合并进 main"
git checkout main
git merge --no-ff "$ORIGIN_BRANCH" -m "merge $ORIGIN_BRANCH into main"

echo "· 推 GitHub main（触发 CI，约 9 分钟）"
git push github main

echo "· 推 Gitee main（无 CI，免费）"
git push origin main

echo "· 切回 $ORIGIN_BRANCH"
git checkout "$ORIGIN_BRANCH"

echo
echo "✓ 完成。CI 进度：https://github.com/Sennagi/mgaide/actions"
echo "  发版（需用户下令）：bash tools/publish_release.sh \"说明\""
