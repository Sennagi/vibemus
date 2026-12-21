#!/usr/bin/env bash
# 日常备份推送：**只推 GitHub 的 dev 分支**，不触发 CI、不消耗 Actions 额度。
#
# 用法：
#   bash tools/push_backup.sh                    # 提交暂存区改动并推到 dev
#   bash tools/push_backup.sh "8.6.698 修复xxx"   # 同上，带提交说明
#
# ── 2026-12-09 用户定的三条铁律 ──
# 1. 日常只推 GitHub dev（本脚本）—— 这就是备份通道，每次改完就推
# 2. 合并到 main 必须等用户下令（见 tools/push_main.sh）
# 3. 发 Release 必须等用户下令，且要同时推 GitHub + Gitee 两个发布仓库
#
# 为什么日常不推 main：`on.push.branches: [main]` 意味着每推一次 main 就跑
# 一次 CI（实测约 9 分钟）。GitHub Actions 私有仓库只有 2000 分钟/月，
# 把 main 当备份通道用，11 天就烧掉 1804 分钟。
#
# 本脚本**不推 Gitee**：Gitee 侧只需要发版时同步，日常备份 GitHub 一份就够。
#
# 不做：合并 main、构建、打 tag、发 Release —— 那些都要用户点头。

set -euo pipefail

cd "$(dirname "$0")/.."
MSG="${1:-}"

# ── 提交暂存区 ──
if ! git diff --cached --quiet 2>/dev/null; then
    if [ -z "$MSG" ]; then
        echo "✗ 暂存区有改动但没有提交说明" >&2
        echo "  用法：bash tools/push_backup.sh \"8.6.698 改了什么\"" >&2
        exit 1
    fi
    git commit -q -m "$MSG"
    echo "· 已提交：$MSG"
elif [ -n "$(git status --porcelain)" ]; then
    echo "⚠ 有未暂存的改动，不会自动加入。先 git add 再跑本脚本。" >&2
fi

BRANCH=$(git rev-parse --abbrev-ref HEAD)
if [ "$BRANCH" = "main" ]; then
    echo "✗ 当前在 main 上。日常开发请用 dev —— 往 main 推会触发 CI。" >&2
    echo "  切过去：git checkout dev" >&2
    exit 1
fi

# ── 推 GitHub dev（不触发 CI）──
git push github "$BRANCH:dev"
echo "✓ 已备份到 GitHub dev 分支（不触发 CI，0 分钟额度）"
echo
echo "合并 main / 发版：等用户下令后再动。"
