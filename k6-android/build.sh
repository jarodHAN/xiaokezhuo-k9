#!/bin/bash
# 不依赖 Gradle：aapt2 -> javac -> d8 -> zipalign -> apksigner
set -e

SDK="$HOME/Library/Android/sdk"
BT="$SDK/build-tools/36.0.0"
AJ="$SDK/platforms/android-37.0/android.jar"
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
PATH="$JAVA_HOME/bin:$PATH"
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

# 每次构建用独立目录：既避免残留污染，也绕开本机的批量删除保护
OUT="build/run-$(date +%Y%m%d-%H%M%S)"
KS="release/k6.jks"
# 签名口令不入库：优先取环境变量，其次读本地未入库文件（release/ 已在 .gitignore 中）
KS_PASS="${K6_KS_PASS:-}"
if [ -z "$KS_PASS" ] && [ -f release/ks-pass.txt ]; then KS_PASS="$(cat release/ks-pass.txt)"; fi
if [ -z "$KS_PASS" ]; then
  echo "缺少签名口令：请设置环境变量 K6_KS_PASS，或把口令写入 release/ks-pass.txt（不入库）。"
  echo "新机器首次构建：可先用 keytool 生成自己的 keystore 并记下口令。"
  exit 1
fi
ALIAS="k6"

mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$OUT/res" release

echo "[1/6] aapt2 compile resources"
"$BT/aapt2" compile --dir res -o "$OUT/res/resources.zip"

echo "[2/6] aapt2 link"
"$BT/aapt2" link \
  -o "$OUT/app-unsigned.apk" \
  -I "$AJ" \
  --manifest AndroidManifest.xml \
  -R "$OUT/res/resources.zip" \
  -A assets \
  --java "$OUT/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 35 \
  --auto-add-overlay

echo "[3/6] javac"
find java "$OUT/gen" -name "*.java" > "$OUT/sources.txt"
javac -encoding UTF-8 --release 17 \
  -classpath "$AJ" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt"

echo "[4/6] d8 dex"
find "$OUT/classes" -name "*.class" > "$OUT/classes.txt"
"$BT/d8" --release --lib "$AJ" --min-api 26 --output "$OUT/dex" @"$OUT/classes.txt"

echo "[5/6] package"
cd "$OUT"
cp app-unsigned.apk app-with-dex.apk
zip -q -j app-with-dex.apk dex/classes.dex
"$BT/zipalign" -f -p 4 app-with-dex.apk app-aligned.apk
cd "$ROOT"

if [ ! -f "$KS" ]; then
  echo "      generating keystore"
  keytool -genkeypair -v -keystore "$KS" -alias "$ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=K6 Desk, OU=Product, O=K6, L=Beijing, C=CN" > /dev/null 2>&1
fi

echo "[6/6] sign"
"$BT/apksigner" sign \
  --ks "$KS" --ks-key-alias "$ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$ROOT/k6-desk-v1.7.1.0.apk" \
  "$OUT/app-aligned.apk"

"$BT/apksigner" verify --print-certs "$ROOT/k6-desk-v1.7.1.0.apk" | head -4
ls -lh "$ROOT/k6-desk-v1.7.1.0.apk"
echo "OK"
