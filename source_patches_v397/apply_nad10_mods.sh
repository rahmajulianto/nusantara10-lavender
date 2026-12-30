#!/usr/bin/env bash
set -euo pipefail
AOSP_ROOT="${1:-$(pwd)}"
PATCH_DIR="$(cd "$(dirname "$0")/patches" && pwd)"

apply_one() {
  local rel="$1"
  local slug="$2"
  echo "=== Applying ${slug}.patch -> ${rel} ==="
  git -C "$AOSP_ROOT/$rel" am --3way "$PATCH_DIR/${slug}.patch"
}

apply_one "frameworks/base" "frameworks_base"
apply_one "frameworks/native" "frameworks_native"
apply_one "packages/apps/DU-Tweaks" "packages_apps_DU-Tweaks"
apply_one "packages/apps/DocumentsUI" "packages_apps_DocumentsUI"
apply_one "packages/apps/Gallery2" "packages_apps_Gallery2"
apply_one "packages/apps/Launcher3" "packages_apps_Launcher3"
apply_one "packages/apps/Settings" "packages_apps_Settings"
apply_one "system/core" "system_core"
apply_one "system/security" "system_security"
apply_one "system/sepolicy" "system_sepolicy"
apply_one "vendor/nusantara" "vendor_nusantara"
apply_one "vendor/themes" "vendor_themes"
echo "All 12 Nusantara v39.7 source patches applied cleanly!"
