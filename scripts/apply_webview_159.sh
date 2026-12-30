#!/usr/bin/env bash
# Applies Chromium System WebView 159.0.8154.80 (arm64-v8a + armeabi-v7a, API 29+)
# into an Android 10 (nad10) tree after `repo sync` on a new build server.
# (The 251 MB APK is hosted as a GitHub Release asset on v39.8 because it exceeds GitHub's 100 MB git blob limit.)
set -euo pipefail

ROM_ROOT="${1:-$(pwd)}"
EXPECTED_SHA256="8085dc8b3504bb739e11637c634d9a7a05e2d74ce8468cee28d73bb21f858e7c"
TARGET_APK="$ROM_ROOT/external/chromium-webview/prebuilt/arm64/webview.apk"
PATCH_FILE="$(cd "$(dirname "$0")/.." && pwd)/patches/webview/external_chromium-webview_Android.mk.patch"
ASSET_URL="https://github.com/rahmajulianto/nusantara10-lavender/releases/download/v39.8/webview-159.0.8154.80-arm64.apk"

mkdir -p "$(dirname "$TARGET_APK")"
if [ -f "$TARGET_APK" ] && echo "$EXPECTED_SHA256  $TARGET_APK" | sha256sum -c --status 2>/dev/null; then
  echo "WebView 159.0.8154.80 already present and verified."
else
  echo "Downloading webview-159.0.8154.80-arm64.apk (251 MB)..."
  if command -v gh >/dev/null 2>&1 && gh auth status >/dev/null 2>&1; then
    gh release download v39.8 -R rahmajulianto/nusantara10-lavender -p webview-159.0.8154.80-arm64.apk -O "$TARGET_APK" --clobber
  else
    curl -fL "$ASSET_URL" -o "$TARGET_APK"
  fi
  echo "$EXPECTED_SHA256  $TARGET_APK" | sha256sum -c -
fi

if ! grep -q "libcrashpad_handler_trampoline.so" "$ROM_ROOT/external/chromium-webview/Android.mk"; then
  git -C "$ROM_ROOT/external/chromium-webview" apply "$PATCH_FILE"
  echo "Applied Android.mk patch for libcrashpad_handler_trampoline.so."
else
  echo "Android.mk already patched."
fi
