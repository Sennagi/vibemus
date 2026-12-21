#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────
# 工程约定自检脚本
#
# 依据：App制作规范要点/01-工程规范_开发者优化思维.md
# 「显式约定要能被验证，否则只是更正式的口头约定」。
#
# 这个脚本把几条已经立下的约定变成可执行的检查，可以本地跑，也可以挂 CI。
# 它不是格式化工具（不做自动修复），只负责**报告违规**并给出退出码。
#
# 用法：  bash tools/check_rules.sh
# 退出码：0 = 全部通过；1 = 有违规
# ─────────────────────────────────────────────────────────────
set -uo pipefail

cd "$(dirname "$0")/.." || exit 1

SRC="app/src/main/java"
FAIL=0

red()  { printf '\033[31m%s\033[0m\n' "$1"; }
grn()  { printf '\033[32m%s\033[0m\n' "$1"; }
dim()  { printf '\033[2m%s\033[0m\n' "$1"; }

section() { printf '\n── %s ──\n' "$1"; }

# ── 规则 1：SharedPreferences 文件名只能出现在 PrefsFiles.kt 里 ──────────
# 例外：注释行（以 // 或 * 开头）不算违规。
section "规则 1 · prefs 文件名唯一出处"
PREF_NAMES="mgaide_prefs|music_prefs|mg_auth|cloud_sync|web_card_store|mcp_settings"
HITS=$(grep -rnE "getSharedPreferences\(\"($PREF_NAMES)\"" "$SRC" --include=*.kt 2>/dev/null || true)
if [ -n "$HITS" ]; then
    red "  ✗ 发现直接写死的 prefs 文件名（应改用 PrefsFiles.*）："
    echo "$HITS" | sed 's/^/      /'
    FAIL=1
else
    grn "  ✓ 没有直接写死的 prefs 文件名"
fi

section "规则 2 · 星号导入基线、应用包路径与业务层依赖"
# Git Bash 上 python3 可能只是 Microsoft Store 的快捷方式。
if python -c 'import sys; sys.exit(sys.version_info < (3, 8))' >/dev/null 2>&1; then
    PYTHON=python
else
    PYTHON=python3
fi
if ! "$PYTHON" -B -X utf8 -m unittest discover -s tools/tests || ! "$PYTHON" -B -X utf8 tools/check_architecture.py; then
    FAIL=1
fi

# ── 规则 3：Release 包不允许残留裸 println ────────────────────────────
# R8 的 -assumenosideeffects 只认 android.util.Log，println 会原样打进正式包。
# 允许的写法：外面套了 BuildConfig.DEBUG 判断（人工确认，这里只报告不判死）。
section "规则 3 · 裸 println 检查（需要人工确认是否为警告级）"
HITS=$(grep -rn "println(" "$SRC" --include=*.kt 2>/dev/null || true)
if [ -n "$HITS" ]; then
    dim "  · 发现 $(echo "$HITS" | wc -l) 处 println，逐条确认是否被 BuildConfig.DEBUG 包住："
    echo "$HITS" | sed 's/^/      /'
else
    grn "  ✓ 没有 println 残留"
fi

# ── 规则 4：依赖版本不应在 build 脚本里重复定义 ────────────────────────
# Version Catalog 已经定义过的版本号，build.gradle.kts 里不该再出现字面量。
section "规则 4 · 版本号不应在构建脚本里重复"
# 只看实际代码行，注释行（// 开头，允许前导空格）不算
HITS=$(grep -nE 'libs/[a-z-]+-[0-9]+\.[0-9]+' app/build.gradle.kts 2>/dev/null | grep -vE ':[[:space:]]*//' || true)
if [ -n "$HITS" ]; then
    red "  ✗ build 脚本里出现硬编码版本号的 libs 引用："
    echo "$HITS" | sed 's/^/      /'
    FAIL=1
else
    grn "  ✓ 构建脚本没有硬编码版本号"
fi

# ── 规则 5：格式约定文件存在且未被清空 ────────────────────────────────
# .editorconfig 管编辑器，.gitattributes 管 Git 检出行为 —— 两者缺一不可：
# 本机 core.autocrlf = true，只有 .editorconfig 的话，shell 脚本检出后仍是 CRLF，
# CI 上直接报 $'\r': command not found。
section "规则 5 · 格式约定文件存在（.editorconfig / .gitattributes）"
if [ -s .editorconfig ]; then
    grn "  ✓ .editorconfig 存在（$(wc -l < .editorconfig) 行）"
else
    red "  ✗ .editorconfig 缺失或为空"
    FAIL=1
fi
if [ -s .gitattributes ]; then
    grn "  ✓ .gitattributes 存在（$(wc -l < .gitattributes) 行）"
else
    red "  ✗ .gitattributes 缺失或为空（shell 脚本会被检出成 CRLF）"
    FAIL=1
fi

# ── 规则 6：构建脚本不堆版本流水 ──────────────────────────────────────
# 来源：PR #12 把 2000 行版本流水从 app/build.gradle.kts 迁到 CHANGELOG.md，
# 合并时被"保护性保留"撤销了一次（见 01-工程规范_开发者优化思维.md 第六节）。
# 这类删除型改动**行为零变化**，编译、测试、体积全绿 —— 没有任何现有检查能发现它被撤销。
# 所以必须专设一条：源文件里不许再出现版本流水，且迁入的目标文件必须存在。
# 判据是"旧位置为空"，不是"新位置有内容"。两者不对称。
section "规则 6 · 构建脚本不堆版本流水（历史记录归 CHANGELOG.md）"
FLOW=$(grep -E '^[[:space:]]*//.*versionCode = [0-9]{5,}' app/build.gradle.kts 2>/dev/null | wc -l | tr -d ' ')
if [ "${FLOW:-0}" -gt 0 ]; then
    red "  ✗ app/build.gradle.kts 里有 $FLOW 行历史版本流水注释（应迁至 CHANGELOG.md）"
    grep -nE '^[[:space:]]*//.*versionCode = [0-9]{5,}' app/build.gradle.kts | head -3 | sed 's/^/      /'
    [ "$FLOW" -gt 3 ] && dim "      …… 共 $FLOW 行"
    FAIL=1
else
    grn "  ✓ 构建脚本没有历史版本流水"
fi
if [ -s CHANGELOG.md ]; then
    grn "  ✓ CHANGELOG.md 存在（$(wc -l < CHANGELOG.md) 行）"
else
    red "  ✗ CHANGELOG.md 缺失或为空（版本流水无处可去）"
    FAIL=1
fi

# ── 规则 7：从巨型类抽出的纯规则，不许在原类里留同名实现 ────────────────
# 来源：L2-1 把曲库富化/去重规则搬进 data/library/LibraryMatchRules.kt。
# 这类「抽出去」的改动同样是删除型：抽完原类里留一份旧实现，编译、测试、真机全绿，
# 两份实现从此各自漂移。判据同样不对称 —— 旧位置必须空，新位置必须有。
section "规则 7 · 抽出的纯规则不在原类重复实现（L2 抽取回退检查）"
VM_FILE="app/src/main/java/com/sennagiapp/mgaide/viewmodel/MusicViewModel.kt"
RULES_FILE="app/src/main/java/com/sennagiapp/mgaide/data/library/LibraryMatchRules.kt"
OLD_HITS=$(grep -nE 'fun musicItemCompletenessScore\(|if \(!item\.url\.isNullOrBlank\(\)\) score \+= 3|fun pick\(primary: String\?, fallback: String\?\)' "$VM_FILE" 2>/dev/null || true)
if [ -n "$OLD_HITS" ]; then
    red "  ✗ MusicViewModel 里又出现了曲库富化/去重的旧实现（应只在 LibraryMatchRules）："
    echo "$OLD_HITS" | sed 's/^/      /'
    FAIL=1
else
    grn "  ✓ MusicViewModel 里没有旧实现残留"
fi
if [ -s "$RULES_FILE" ]; then
    MISSING=""
    for fn in completenessScore replaces mergeField enrich titleArtistKey; do
        grep -qE "fun $fn\(" "$RULES_FILE" 2>/dev/null || MISSING="$MISSING $fn"
    done
    if [ -n "$MISSING" ]; then
        red "  ✗ LibraryMatchRules 缺少函数：$MISSING"
        FAIL=1
    else
        grn "  ✓ LibraryMatchRules 五个纯函数在位（$(wc -l < "$RULES_FILE") 行）"
    fi
else
    red "  ✗ LibraryMatchRules.kt 缺失或为空（规则被删了却没地方去）"
    FAIL=1
fi

# ── 规则 8：OkHttpClient 只能由 AppHttp 统一提供 ──────────────────────
# 多实例会各自维护独立连接池与 Dispatcher 线程池，丢掉 HTTP/2 与 TLS 复用。
section "规则 8 · OkHttpClient 唯一出处（AppHttp）"
HTTP_HITS=$(grep -rnE "OkHttpClient(\.Builder)?\(\)" "$SRC" --include=*.kt 2>/dev/null \
    | grep -v "data/network/AppHttp\.kt:" \
    | grep -vE ':[0-9]+:[[:space:]]*(//|\*)' || true)
if [ -n "$HTTP_HITS" ]; then
    red "  ✗ 发现直接新建 OkHttpClient（应改用 AppHttp.client / AppHttp.newBuilder()）："
    echo "$HTTP_HITS" | sed 's/^/      /'
    FAIL=1
else
    grn "  ✓ 所有网络客户端均复用 AppHttp"
fi

# ── 规则 9：Gson 只能由 AppJson 统一提供 ────────────────────────────────
# Gson 线程安全且内部缓存反射 TypeAdapter，重复构造会丢失缓存并增加 GC。
section "规则 9 · Gson 唯一出处（AppJson）"
GSON_HITS=$(grep -rnE "\bGson\(\)" "$SRC" --include=*.kt 2>/dev/null \
    | grep -v "data/local/AppJson\.kt:" \
    | grep -vE ':[0-9]+:[[:space:]]*(//|\*)' || true)
if [ -n "$GSON_HITS" ]; then
    red "  ✗ 发现直接新建 Gson()（应改用 AppJson.gson）："
    echo "$GSON_HITS" | sed 's/^/      /'
    FAIL=1
else
    grn "  ✓ 所有序列化均复用 AppJson"
fi

# ── 规则 10：播放界面外壳的轮廓只能由一条曲线决定 ────────────────────────
# 2026-12-09 用户连续三次反馈同一个病根：
#   「过渡态的描边一开始是承接不上 mini 播放器的」
#   「过渡态的阴影还是圆角对不上的样子」
#   「能看到是圆角上的描边不连续，阴影也对不上圆角」
#
# 前两版都在"造一个 Shape 去追玻璃着色器"，方向错了。参考 Melox 才看清：
#   · GlassShape 的 smoothing **只作用于着色器**，createOutline / Modifier.clip
#     永远画标准圆角（Melox 内联 KDoc 原话）。
#   · 所以正确做法是把 smoothing 设成 0，让着色器也退回标准圆角，
#     与 clip / dropShadow 共用同一条曲线（Melox 就这么干）。
#
# 这条规则钉住三件事：smoothing=0、形状单源、三个消费点都在。
section "规则 10 · 播放界面外壳轮廓单源（smoothing = 0 + 形状单源）"
SHELL_FILE="$SRC/com/sennagiapp/mgaide/ui/components/playback/PlayerSheetTransition.kt"
if [ -f "$SHELL_FILE" ]; then
    SHELL_FAIL=0
    # ① 玻璃的 GlassShape 必须显式 smoothing = 0f
    if ! grep -q 'smoothing = 0f' "$SHELL_FILE"; then
        red "  ✗ 玻璃的 GlassShape 必须显式 smoothing = 0f ——"
        red "    否则着色器画超椭圆、clip 画标准圆角，描边与阴影永远对不上"
        SHELL_FAIL=1
    fi
    # ② 不许另造标准圆角形状
    SHELL_HITS=$(grep -nE 'RoundedCornerShape\(with\(density\) \{ corner|squircleClip\(with\(density\) \{.*corner' "$SHELL_FILE" \
        | grep -vE ':[0-9]+:[[:space:]]*(//|\*)' || true)
    if [ -n "$SHELL_HITS" ]; then
        red "  ✗ 外壳不许另造形状（统一走 shellGlassShape / shellShape）："
        echo "$SHELL_HITS" | sed 's/^/      /'
        SHELL_FAIL=1
    fi
    # ③ 三个消费点必须都在：裁剪、投影、玻璃 shape
    for token in '.clip(shellShape)' '.dropShadow(' 'shape = shellGlassShape'; do
        if ! grep -qF "$token" "$SHELL_FILE"; then
            red "  ✗ 缺少 \`$token\` —— 外壳的裁剪 / 投影 / 玻璃形状掉了"
            SHELL_FAIL=1
        fi
    done
    if [ "$SHELL_FAIL" -eq 0 ]; then
        grn "  ✓ smoothing = 0；裁剪 / 投影 / 玻璃形状同源"
    else
        FAIL=1
    fi
else
    red "  ✗ 找不到 PlayerSheetTransition.kt"
    FAIL=1
fi

printf '\n'
if [ "$FAIL" -eq 0 ]; then
    grn "全部规则通过。"
else
    red "存在违规，见上方 ✗ 项。"
fi
exit "$FAIL"
