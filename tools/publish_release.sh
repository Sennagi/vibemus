#!/usr/bin/env bash
# MGAide 发布到 GitHub Release（只留最新一个）
#
# 前置：tools/set_github_token.py 已把 GITHUB_TOKEN / GITHUB_REPO 写进 local.properties
#
# 用法：
#   bash tools/publish_release.sh                 # 用当前 versionName，说明留空
#   bash tools/publish_release.sh "改动说明"       # 带发布说明
#
# 做什么：
#   1. 从 build.gradle.kts 读 versionName
#   2. 打 tag 并推 github（已存在则跳过）
#   3. 删掉所有旧 Release
#   4. 建新 Release 并上传 APK
#   5. 校验资产字节数
#
# 不做：git commit / push 代码 —— 那些走常规流程，别混进来。

set -euo pipefail

cd "$(dirname "$0")/.."
REPO_DIR="$PWD"
NOTES="${1:-}"

# ── 读 token ──
if [ ! -f local.properties ]; then
    echo "✗ 找不到 local.properties" >&2
    exit 1
fi
TOKEN=$(grep "^GITHUB_TOKEN=" local.properties | cut -d= -f2- || true)
REPO=$(grep "^GITHUB_REPO=" local.properties | cut -d= -f2- || true)
if [ -z "$TOKEN" ]; then
    echo "✗ local.properties 里没有 GITHUB_TOKEN" >&2
    echo "  先双击 tools/设置GitHub-Token.cmd 录入" >&2
    exit 1
fi
REPO="${REPO:-Sennagi/mgaide}"

API="https://api.github.com/repos/$REPO"
AUTH=(-H "Authorization: Bearer $TOKEN" -H "X-GitHub-Api-Version: 2022-11-28")

# ── 读版本 ──
VERSION=$(grep -oP 'versionName = "\K[^"]+' app/build.gradle.kts | head -1)
if [ -z "$VERSION" ]; then
    echo "✗ 读不到 versionName" >&2
    exit 1
fi
TAG="v$VERSION"
APK="app/build/outputs/apk/release/app-release.apk"

echo "版本：$VERSION"
echo "标签：$TAG"

if [ ! -f "$APK" ]; then
    echo "✗ APK 不存在，先跑 ./gradlew :app:assembleRelease" >&2
    exit 1
fi
APK_SIZE=$(stat -c %s "$APK" 2>/dev/null || stat -f %z "$APK")
echo "APK ：$APK_SIZE 字节"

# ── tag ──
if git rev-parse "$TAG" >/dev/null 2>&1; then
    echo "· tag $TAG 已存在，跳过创建"
else
    git tag "$TAG"
    echo "· 已创建 tag $TAG"
fi
git push github "$TAG" 2>&1 | tail -2 || echo "· tag 已推过"

# ── 删旧 release ──
# ⚠️ 不能用 grep '"id":' 抓 —— 资产 id 也在响应里，会被当成 release id 误删（404 噪声）。
# 用 python 按结构解析，只取 release 的顶层 id。
echo "· 清理旧 Release"
OLD_IDS=$(curl -s "${AUTH[@]}" "$API/releases" | py -c "
import json,sys
try:
    for r in json.load(sys.stdin):
        print(r['id'])
except Exception:
    pass
")
for id in $OLD_IDS; do
    code=$(curl -s -o /dev/null -w "%{http_code}" -X DELETE "${AUTH[@]}" "$API/releases/$id")
    echo "    删除 $id → HTTP $code"
done

# ── 建新 release ──
echo "· 创建 Release $TAG"
BODY=$(py -c "
import json,sys
print(json.dumps({
    'tag_name': sys.argv[1],
    'name': 'MGAide ' + sys.argv[2],
    'body': sys.argv[3] or 'MGAide ' + sys.argv[2],
    'draft': False,
    'prerelease': False,
}))" "$TAG" "$VERSION" "$NOTES")

REL_ID=$(curl -s -X POST "${AUTH[@]}" -H "Content-Type: application/json" \
    -d "$BODY" "$API/releases" | py -c "
import json,sys
try: print(json.load(sys.stdin).get('id',''))
except Exception: print('')
")

if [ -z "$REL_ID" ]; then
    echo "✗ 创建 Release 失败" >&2
    exit 1
fi
echo "    release id = $REL_ID"

# ── 传 APK ──
echo "· 上传 APK"
RESP=$(curl -s -X POST "${AUTH[@]}" \
    -H "Content-Type: application/vnd.android.package-archive" \
    --data-binary @"$APK" \
    "https://uploads.github.com/repos/$REPO/releases/$REL_ID/assets?name=MGAide-$VERSION.apk")

REMOTE_SIZE=$(echo "$RESP" | py -c "
import json,sys
try: print(json.load(sys.stdin).get('size',''))
except Exception: print('')
")
if [ "$REMOTE_SIZE" = "$APK_SIZE" ]; then
    echo "    ✓ 上传完成，$REMOTE_SIZE 字节，与本地一致"
else
    echo "    ⚠ 字节数不符：本地 $APK_SIZE / 远端 ${REMOTE_SIZE:-未知}"
fi

echo
echo "完成：https://github.com/$REPO/releases/tag/$TAG"
echo "（私有仓库，下载页需登录；API 下载需带 token）"
