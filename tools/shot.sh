#!/usr/bin/env bash
# 截取手机屏幕，输出可用的 PNG。
# 用法：bash tools/shot.sh <输出文件名(不含扩展名)>
#
# 为什么需要这个脚本：
#  - 这台机器有多个 display，`screencap` 会把
#    "[Warning] Multiple displays were found..." 直接写进 PNG 文件本身（不是 stderr），
#    不剥离的话图片打不开；
#  - Git Bash 会把 `/sdcard/xxx` 当成本地路径转换掉，所以不用 `adb shell screencap 文件`
#    + `adb pull`，直接用 `exec-out` 走管道。
set -euo pipefail

ADB="/c/Users/senna/AppData/Local/Android/Sdk/platform-tools/adb"
DEV="192.168.10.248:5555"
OUT="${1:-shot}"
RAW="/d/All_Project/_raw_${OUT}.png"
DST="/d/All_Project/${OUT}.png"

"$ADB" -s "$DEV" exec-out screencap -p 2>/dev/null > "$RAW"

py -c "
import io, os, sys
raw = io.open(sys.argv[1], 'rb').read()
sig = b'\x89PNG\r\n\x1a\n'
i = raw.find(sig)
if i < 0:
    sys.exit('找不到 PNG 签名')
io.open(sys.argv[2], 'wb').write(raw[i:])
os.remove(sys.argv[1])
print(sys.argv[2], len(raw) - i, 'bytes, 剥离', i, '字节警告')
" "$RAW" "$DST"
