#!/usr/bin/env bash
# MGAide 发布到 Gitee Release（累积保留，不删旧的）
#
# ⚠️ 本脚本只在本对话约定下使用，不写进 AGENTS.md。
#
# 用法：
#   bash tools/publish_gitee_release.sh                 # 用当前 versionName，说明留空
#   bash tools/publish_gitee_release.sh "改动说明"       # 带发布说明
#
# 做什么：
#   1. 从 build.gradle.kts 读 versionName
#   2. 建 Gitee Release（同名 tag 已存在则复用；tag 落在 Release 仓库默认分支上）
#   3. 上传 APK 附件
#   4. 校验附件字节数
#
# 不做：git commit / push 代码 —— 那些走常规流程。
#
# 2026-12-04 用户口径：Gitee Release 改发到专用下载仓库 sennagi/mgaide-release
# （该仓库只有 README + Release 附件，不放源码；tag 也不打进源码仓库）。
#
# 与 publish_release.sh（GitHub）的差异：
#   · Gitee API 用 access_token 查询参数，不用 Authorization 头；
#   · 附件上传地址带在 release 响应的 assets.upload 里，不是固定路径；
#   · 删 Release 会连下载次数一起丢，所以这里不删，累积保留。

set -euo pipefail

cd "$(dirname "$0")/.."
NOTES="${1:-}"

if [ ! -f local.properties ]; then
    echo "✗ 找不到 local.properties" >&2
    exit 1
fi
TOKEN=$(grep "^GITEE_TOKEN=" local.properties | cut -d= -f2- || true)
REPO=$(grep "^GITEE_REPO=" local.properties | cut -d= -f2- || true)
if [ -z "$TOKEN" ]; then
    echo "✗ local.properties 里没有 GITEE_TOKEN" >&2
    exit 1
fi
REPO="${REPO:-sennagi/mgaide-release}"

API="https://gitee.com/api/v5/repos/$REPO"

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

# Gitee 建 Release 时 target_commitish 必填：tag 打在 Release 仓库自己的默认分支上
#（该仓库只有 README/截图，没有源码提交，tag 仅作 Release 锚点）。
BRANCH=$(curl -s -m 60 "$API?access_token=$TOKEN" | py -c "
import json,sys
try: print(json.load(sys.stdin).get('default_branch','') or 'master')
except Exception: print('master')
")
echo "Release 仓库默认分支：$BRANCH"

# ── 查同名 release ──
echo "· 查同名 Release"
REL_ID=$(curl -s -m 60 "$API/releases/tags/$TAG?access_token=$TOKEN" | py -c "
import json,sys
try:
    d = json.load(sys.stdin)
    print(d.get('id','') if isinstance(d, dict) else '')
except Exception:
    print('')
")

if [ -z "$REL_ID" ]; then
    echo "· 创建 Release $TAG"
    # Gitee 与 GitHub 不同：target_commitish 是**必填**，不传报 "target_commitish is missing"
    BODY=$(py -c "
import json,sys
print(json.dumps({
    'tag_name': sys.argv[1],
    'target_commitish': sys.argv[4],
    'name': 'MGAide ' + sys.argv[2],
    'body': sys.argv[3] or 'MGAide ' + sys.argv[2],
    'prerelease': False,
}))" "$TAG" "$VERSION" "$NOTES" "$BRANCH")

    REL_ID=$(curl -s -m 60 -X POST \
        -H "Content-Type: application/json" \
        -d "$BODY" "$API/releases?access_token=$TOKEN" | py -c "
import json,sys
try: print(json.load(sys.stdin).get('id',''))
except Exception: print('')
")

    if [ -z "$REL_ID" ]; then
        echo "✗ 创建 Release 失败" >&2
        exit 1
    fi
else
    echo "· 复用已有 Release id=$REL_ID"
fi
echo "    release id = $REL_ID"

# ── 清理同名旧附件 ──
# 重跑脚本会给同一个 Release 再传一份同名附件，Gitee 不会覆盖而是叠加。
# 先列出该 Release 的附件，把同名的删掉，保证 Download 页只有一个。
APK_NAME="MGAide-$VERSION.apk"
export APK_NAME
OLD_ATTACH=$(curl -s -m 60 "$API/releases/$REL_ID/attach_files?access_token=$TOKEN" | py -c "
import json,sys,os
name = os.environ['APK_NAME']
try:
    for a in json.load(sys.stdin):
        if a.get('name') == name:
            print(a.get('id'))
except Exception:
    pass
" 2>/dev/null || true)
for aid in $OLD_ATTACH; do
    code=$(curl -s -m 60 -o /dev/null -w "%{http_code}" -X DELETE \
        "$API/releases/$REL_ID/attach_files/$aid?access_token=$TOKEN")
    echo "    删同名旧附件 $aid → HTTP $code"
done

echo "· 上传 APK"
# Gitee 的附件接口是 POST /releases/{id}/attach_files，二进制字段名 file。
# 响应里没有 upload 预签名地址（这点也和 GitHub 不同），直接 multipart POST。
# 用 filename= 指定远端名：curl 默认取本地路径末段（app-release.apk），
# 下载页看不出是哪个版本，这里对齐 GitHub 的 MGAide-<ver>.apk。
RESP=$(curl -s -m 900 -X POST \
    -F "file=@$APK;type=application/vnd.android.package-archive;filename=MGAide-$VERSION.apk" \
    "$API/releases/$REL_ID/attach_files?access_token=$TOKEN")

REMOTE_SIZE=$(echo "$RESP" | py -c "
import json,sys
try: print(json.load(sys.stdin).get('size',''))
except Exception: print('')
")
if [ "$REMOTE_SIZE" = "$APK_SIZE" ]; then
    echo "    ✓ 上传完成，$REMOTE_SIZE 字节，与本地一致"
else
    echo "    ⚠ 字节数不符：本地 $APK_SIZE / 远端 ${REMOTE_SIZE:-未知}"
    echo "$RESP" | head -c 400
fi

echo
echo "完成：https://gitee.com/$REPO/releases/tag/$TAG"
