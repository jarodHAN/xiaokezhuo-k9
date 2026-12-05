#!/bin/bash
# 小课桌 K6 · Mac 版：swiftc 直接编译原生 AppKit 应用并打包 .app（无需 Xcode 工程）
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

OUT="build"
APP="$OUT/小课桌K6.app"
BIN="$OUT/K6DeskMac"

mkdir -p "$OUT" "$APP/Contents/MacOS" "$APP/Contents/Resources"

echo "[1/2] swiftc 编译"
swiftc -O -o "$BIN" Sources/*.swift

echo "[2/2] 打包 .app"
cp "$BIN" "$APP/Contents/MacOS/K6DeskMac"
cp Info.plist "$APP/Contents/Info.plist"
rm -rf "$APP/Contents/Resources/assets"
cp -R assets "$APP/Contents/Resources/assets"
codesign --force --sign - "$APP" >/dev/null 2>&1 || echo "  (ad-hoc 签名跳过或失败)"

echo "OK: $APP"
ls -lh "$BIN"
