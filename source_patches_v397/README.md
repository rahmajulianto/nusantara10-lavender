# Nusantara 5.8 LTS (`nad-10`) Lavender Full Source Sync (`v39.7`, Linux `4.4.302-perf`)

## 1. 13 Direct GitHub Repos in `lavender.xml` (`rahmajulianto/*`, branch `nad-10`)
Copy `lavender.xml` into `.repo/local_manifests/lavender.xml` before `repo sync`:
- `device/xiaomi/lavender` -> `rahmajulianto/android_device_xiaomi_lavender`
- `device/xiaomi/sdm660-common` -> `rahmajulianto/android_device_xiaomi_sdm660-common`
- `kernel/xiaomi/sdm660` -> `rahmajulianto/android_kernel_xiaomi_sdm660` (Linux `4.4.302-perf` + BakaSU 42701 + SUSFS v2.4.0 + ROM Stealth `v39.6`/`v39.7`, 57/57 kernel audit OK)
- `vendor/xiaomi/lavender` -> `rahmajulianto/proprietary_vendor_xiaomi_lavender`
- `vendor/xiaomi/sdm660-common` -> `rahmajulianto/proprietary_vendor_xiaomi_sdm660-common`
- `external/stealth_native` -> `rahmajulianto/android_external_stealth_native`
- `packages/apps/StealthLocation` -> `rahmajulianto/android_packages_apps_StealthLocation`
- `packages/apps/StealthProfiles` -> `rahmajulianto/android_packages_apps_StealthProfiles`
- `art` -> `rahmajulianto/android_art`
- `bionic` -> `rahmajulianto/android_bionic`
- `build/make` -> `rahmajulianto/android_build` (`PLATFORM_SECURITY_PATCH := 2026-12-05`)
- `build/soong` -> `rahmajulianto/android_build_soong`
- `frameworks/av` -> `rahmajulianto/android_frameworks_av`

## 2. 12 Lossless Binary Patches for Remaining Upstream Nusantara Repos
After `repo sync`, apply all 12 patches in one command:
```bash
./apply_nad10_mods.sh /path/to/nad10
```
Private release signing keys (`vendor/nusantara/signing/keys/`) are excluded by `.gitignore` and must be supplied locally on the build host.
