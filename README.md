# NusantaraProject 5.8 LTS MOD "Tangkuban Perahu" for Redmi Note 7 (`lavender`)

## Latest Release: v38 + ROM Stealth v39.4 Final (30 Dec 2026)

- **ROM OTA ZIP**: `Nusantara-EOL-lavender-30122026-v38-ROMStealth-v39.4-BakaSU42701-SUSFSv240-BRENE-Final.zip` (`980,090,083` bytes)
  - SHA-256: `6dd9dec53088ce49302fb30f20ca0adabec44aabaab28d2805b2a82d645a6f13`
- **GApps ZIP**: `PixelGApps-Core-Q-lavender.zip` (`82 MB`)
  - SHA-256: `3df787912a00861d1be53e742b2f72de074f8aaee7671d5f383e263923f4eda8`
- **Kernel**: `4.4.247-perf #14` (BakaSU `42701` + SUSFS `v2.4.0` + BRENE native hardening, SELinux `Enforcing`)
- **Highlights**:
  - **Auto-Protect Apps (Zero Manual Input)**: ON by default across Hide Dev/ADB, Hide Mock Location, Hide App List, and Hide Accessibility, with instant `ACTION_PACKAGE_ADDED` enrollment, optional Auto-Isolate New App Profiles, and Auto-Protect Exclusions picker.
  - **Raw `SVC #0` & Shopee/ShopeePay Hardening**: Kernel filtering for `xattr`, `inotify_add_watch`, `/proc/net/{unix,tcp,tcp6}`, `sysinfo`, `/proc/%d/attr/prev`, `/dev/__properties__/*`, plus native NDK `AMediaDrm_getPropertyByteArray("deviceUniqueId")` (`libmediandk.so` 64+32-bit) and per-profile `boot_count` / `Phenotype_boot_count`.
  - **Detector Verification on Redmi Note 7 (`lavender`, Android 10)**: Honeypot Detector v2.6.1 `Attest/TEE: PASS (0/100)` + `VFS/Kernel: PASS (0/100)` (`[C5]`, `[B6]` x2, `[B14]` all CLEAN); Duck Detector `0 Danger` (`Mount` clean, `FindSulist` `0/25`); Shopee, ShopeePay, BRImo, Livin', GoPay all verified launching cleanly with 0 crashes.
  - **UI/UX Polish**: Zero-crash / zero-flicker Settings (`NadClearSystemOverlay` opaque surfaces), cohesive Christmas MD3 About Phone redesign, updated in-Settings v38 card Changelog, restored Stealth GPS launcher icon, and working Stay Awake on USB without enabling Developer Options.


Pure Vanilla Android 10 (`nad_lavender-user`, SELinux `Enforcing`, `user/release-keys`, Christmas Edition + ROM Stealth) maintained by **@admsoloraya**.

## Latest Verified Build (`v38 + ROM Stealth v39.3 + AlwaysStrong + BakaSU/SUSFS v1.5.5` / 29 Dec 2026)

- **ROM ZIP**: `Nusantara-EOL-lavender-28122026-v38-ROMStealth-v39.1-AlwaysStrong-Final.zip` (`935 MB` / `980,068,243 B`)
- **SHA-256**: `4d54c84cd300ae1d886b928f0d8740b2320cf5063d75b1ceb82446d9b821c4de`
- **Kernel**: `Linux 4.4.247-perf #10` (BakaSU + SUSFS v1.5.5 + ROM Stealth v39.2, commit `0ea8211a`, `boot.img` SHA-256 `48c27bf81e10ed7a963eba0d70cf3fae42e7ff903501e5ae69a7f9627cdcbc81`)
- **Play Integrity**: `Device is certified` + `[MEETS_BASIC_INTEGRITY, MEETS_DEVICE_INTEGRITY, MEETS_STRONG_INTEGRITY]` (native `AlwaysStrongEngine`, zero Zygisk, native MD3 Christmas Settings UI + RKP Manufacturer Auto-Match)
- **Duck Detector**: `0 Danger`, `0 Warning`, `22 Ready`, `0 Pending`, `Overview: Clear` (`Location Risk: No local contract mismatch observed`)
- **Zero-Real-Location-Leak StealthLocation**: GMS `FusedLocationProvider` (`fine` & `coarse`) and all `LocationManager` providers (`gps`/`network`/`fused`/`passive`) stay 100% locked onto `StealthLocation` with `isFromMockProvider() == false` for all user apps (enrolled & unenrolled), while real Wi-Fi/Cell/GNSS/NMEA triangulation is blocked for user apps, GMS NLP, and Qualcomm IZat without breaking Settings Wi-Fi UI scanning.
- **Banking & Wallet Live Check (`lavender`)**:
  - `ShopeePay` (`com.shopeepay.id`): passes phone login cleanly with zero `error: 90309999` and zero `RenderThread` crashes in both `default` and spoofed `TEST12` (`Mi MIX 3 5G`) profiles with `Deep Native Property Sync = ON`, zero `libandroid_prop_compat.so` inline-hooking of `libc.so`, full caller-aware `ro.board.platform` spoofing in Bionic, and zero host `ro.ril.miui.imei0/1`, `ro.boot.cpuid`, `ro.odm.build.version.incremental`, or `ro.boot.bootreason` leaks.
  - `BRImo` (`id.co.bri.brimo`) and `Livin' by Mandiri` (`id.bmri.livin`) pass Promon SHIELD / DexGuard and reach welcome/login UI cleanly (`0` crashes).
  - `GoPay`, `Play Store`, `StealthLocation`, and `StealthProfiles` run cleanly with `0` `SIGSEGV`.
- **Full Patch Export**: [`patches/v39_2_alwaysstrong_final/`](patches/v39_2_alwaysstrong_final/) + [`scripts/repack_v38_full_native.sh`](scripts/repack_v38_full_native.sh).
- **Porting ke ROM & HP Lain**: ikuti panduan langkah demi langkah lengkap di [`rom-stealth/docs/PORTING_OTHER_ROM.md`](https://github.com/rahmajulianto/rom-stealth/blob/main/docs/PORTING_OTHER_ROM.md) (mencakup kernel Non-GKI `4.4`-`5.4` + `JackA1ltman/NonGKI_Kernel_Build_2nd` SUSFS `v2.4.0`/BakaSU, GKI `5.10`-`6.12`, clean Bionic `v39.3`, Native HMA, Native AlwaysStrong, Zero-Real-Location-Leak, dan integrasi Device/Vendor tree).

### Previous Build (`v38 + ROM Stealth v39 MockFix v2` / 28 Dec 2026)

- **ROM ZIP**: `Nusantara-EOL-lavender-27122026-v38-ROMStealth-v39-MockFix-v2.zip` (`934 MB`)
- **SHA-256**: `1dac6754960dc4e41f3af6c3bb5cfea0d628cc5996677ef853b7b17ed0e6b1f4`
- **Kernel**: `Linux 4.4.247-perf #8` (BakaSU + ROM Stealth v39.0)
- **Storage Encryption**: Decrypted by default (`vendor/etc/fstab.qcom` `encryptable=footer`, `ro.crypto.state=unencrypted` after Format Data)
- **StealthLocation Fix**: `isTrustedStealthMockCaller()` in `LocationManagerService.java` accepts privileged `/system/priv-app/StealthLocation/` (`FLAG_SYSTEM` + `isPrivilegedApp()` + exact UID match), eliminating `MOCK_LOCATION` denial across signing keys; live-verified start/drag/stop across `gps`, `network`, and `fused` with no `mock` flag and no Developer Options mock toggle required.

## Base Release (`v38` / 27 Dec 2026)

- **ROM ZIP**: `Nusantara-EOL-lavender-27122026-UNOFFICIAL-v38.zip` (`882 MB`, download from [GitHub Releases](https://github.com/rahmajulianto/nusantara10-lavender/releases/tag/v38))
- **SHA-256**: `1c675d20ba6b6d96303875f511f6f132dc67db04b9736db88491324e2ad23811`
- **Kernel**: `Linux 4.4.247-perf #42` (BakaSU + ROM Stealth)
- **Build Type**: Vanilla Build (no GApps bundled, `addon.d` stripped for stealth)
- **SELinux**: `Enforcing` (`0` AVC denials on `sys_cfg_sync`)
- **Sources**:
  - Device Tree: [`rahmajulianto/android_device_xiaomi_lavender`](https://github.com/rahmajulianto/android_device_xiaomi_lavender) (`nad-10`)
  - Kernel Source: [`rahmajulianto/android_kernel_xiaomi_sdm660`](https://github.com/rahmajulianto/android_kernel_xiaomi_sdm660) (`nad-10`)
  - Vendor Blobs: [`rahmajulianto/proprietary_vendor_xiaomi_lavender`](https://github.com/rahmajulianto/proprietary_vendor_xiaomi_lavender) (`nad-10`)
  - ROM Stealth Stack: [`rahmajulianto/rom-stealth`](https://github.com/rahmajulianto/rom-stealth) (`main`)
  - Local Manifest: [`local_manifests/lavender.xml`](local_manifests/lavender.xml)
  - StealthLocation App: [`packages/apps/StealthLocation`](packages/apps/StealthLocation)

### Live Hardware Verification (`Redmi Note 7` / `lavender`)

- Cold boot `SELinux=Enforcing`, `BOOT_COMPLETED=1`, `0` AVC denials for `sys_cfg_sync` rootless daemon
- Kernel mount filter (`fs/proc_namespace.c`): `UID 0` sees standard mounts (`2` hits), while user app `UID 10206` sees **`0` matches** for `usb-ffs`, `/adb`, `magisk`, and `kernelsu` in `/proc/self/mounts` and `/proc/self/mountinfo`
- Virtual display filter (`DisplayManager.java`): hides non-default `TYPE_VIRTUAL`, `TYPE_OVERLAY`, and `TYPE_WIFI` displays (`scrcpy` / screen share) from enrolled apps
- Realistic location telemetry (`StealthLocation` + `LocationManagerService`): distinct `gps`, `fused`, and `network` providers with vertical/speed/bearing accuracies (`vAcc`, `sAcc`, `bAcc`) and zero `mock` flag; `rom_stealth_hide_mock_global=1` auto-enabled
- Multi-profile isolation verified live across separate app containers (`data`, `user_de`, `Android/data`, `keystore`, per-profile `SSAID`/`GAID`/`GSF_ID`/`APP_SET_ID`/`MEDIA_DRM_ID`/`BOOT_ID`/`SOC_SERIAL`/`UPTIME_OFF`)
- `libTEESimulator.so` (`AlwaysStrong` / `TrickyStore`) remains cleanly injected into `keystore` without interference
- Smoothness verified on SDM660 (`early_gl_app_phase_offset_ns=1500000`, triple framebuffer `NUM_FRAMEBUFFER_SURFACE_BUFFERS=3`, `interactive` + `cpu_boost` + `schedtune` tuning, zero-allocation drawables)

---

## Screenshots (Live on Redmi Note 7 `lavender`)

### Lockscreen, Home, App Drawer & Volume Panel

| Lockscreen | Homescreen (Christmas Wi-Fi & Status Bar) | App Drawer |
| :---: | :---: | :---: |
| ![Lockscreen](screenshots/01_lockscreen.png) | ![Homescreen](screenshots/02_homescreen.png) | ![App Drawer](screenshots/06_app_drawer.png) |

| Quick Settings (Light) | Quick Settings (Dark) | Volume Panel |
| :---: | :---: | :---: |
| ![QS Light](screenshots/03_qs_light.png) | ![QS Dark](screenshots/04_qs_dark.png) | ![Volume Panel](screenshots/05_volume_panel.png) |

### Settings, Nusantara Wings & ROM Stealth

| Settings (Light) | Settings (Dark) | About Phone (Light) |
| :---: | :---: | :---: |
| ![Settings Light](screenshots/07_settings_light.png) | ![Settings Dark](screenshots/08_settings_dark.png) | ![About Phone Light](screenshots/09_about_phone_light.png) |

| About Phone (Dark) | Nusantara Wings | ROM Stealth Settings |
| :---: | :---: | :---: |
| ![About Phone Dark](screenshots/10_about_phone_dark.png) | ![Nusantara Wings](screenshots/11_nusantara_wings.png) | ![ROM Stealth](screenshots/12_rom_stealth.png) |

---

## Highlights

- **Christmas Edition UI & Smoothness (`v35`)**:
  - Multi-color Christmas Wi-Fi status bar indicator and 55 custom Christmas XML vector icons across Quick Settings, Lockscreen, Volume Panel, Launcher3, Settings, and NusantaraWings.
  - Display pipeline and scheduler tuning for SDM660 (`early_gl_app_phase_offset_ns=1500000`, `NUM_FRAMEBUFFER_SURFACE_BUFFERS=3`, `interactive` governor + `cpu_boost` + `schedtune`).
- **Rootless SELinux & Multi-Profile Stability (`v36 - v37`)**:
  - Dedicated `u:r:sys_cfg_sync:s0` SELinux policy running cleanly in `Enforcing` mode with `0` AVC denials.
  - 4x faster profile switching in `sys_cfg_ctl`, 32-bit `mksh` overflow fix on `INSTALL_TIME`/`UPDATE_TIME`, `ProfileBridge` timeout raised to `30s`, and `UID 0` fallback fix in `AppProfileDetailActivity`.
- **Anti-Fraud & Location Hardening (`v38`)**:
  - Kernel `/proc/self/mounts` and `/proc/self/mountinfo` filter (`fs/proc_namespace.c`) hiding `usb-ffs`, `/adb`, `adb`, `magisk`, and `kernelsu` from `uid >= 10000`.
  - `DisplayManager.getDisplays()` filter hiding virtual/overlay/Wi-Fi presentation displays from enrolled apps.
  - Per-provider realistic telemetry in `StealthLocation` and `LocationManagerService` (`gps` 3.2-5.8m + `vAcc`/`sAcc`/`bAcc`; `fused` micro-jittered with 15-45ms delta; `network` 14-26m offset without altitude/speed/bearing).
  - Android version compatibility badges (`Android <ver> (Match)` / `(Mismatch)` + `A10`) in `DevicePickerActivity`.

---

## Installation & Update Guide

### Dirty Flash (Updating to Latest Final `v38 + ROM Stealth v39.3`, Data & Profiles Preserved)

> **Note:** This is a Vanilla build with `addon.d` removed for stealth hygiene. Always re-flash GApps right after dirty-flashing the ROM.

1. Copy `Nusantara-EOL-lavender-28122026-v38-ROMStealth-v39.1-AlwaysStrong-Final.zip` and `NikGapps-core-arm64-10-20260204-signed.zip` to `/sdcard/`.
2. Boot into Custom Recovery (OrangeFox / TWRP).
3. **Do NOT wipe Data.**
4. Flash `Nusantara-EOL-lavender-28122026-v38-ROMStealth-v39.1-AlwaysStrong-Final.zip`.
5. Immediately flash `NikGapps-core-arm64-10-20260204-signed.zip` (without rebooting in between).
6. *(Optional, recommended for stealth)* Remove GApps leftovers in Recovery Terminal:
   ```sh
   mount /system_root 2>/dev/null || mount /system 2>/dev/null
   rm -rf /system_root/system/addon.d /system_root/system/etc/nikgapps_logs /system/addon.d /system/etc/nikgapps_logs /sdcard/NikGapps
   ```
7. Wipe **Dalvik / ART Cache** and **Cache** only.
8. Reboot System.

### Clean Flash (Coming from Another ROM)

1. Boot into Custom Recovery (OrangeFox / TWRP).
2. Wipe **Dalvik / ART Cache**, **Cache**, **System**, **Vendor**, and **Data**.
3. Flash `Nusantara-EOL-lavender-28122026-v38-ROMStealth-v39.1-AlwaysStrong-Final.zip`.
4. Flash `NikGapps-core-arm64-10-20260204-signed.zip`.
5. Format Data (`yes`) if migrating from an encrypted ROM (this build keeps `/data` decrypted by default via `encryptable=footer`).
6. Reboot System.

### Recommended `StealthProfiles` Settings

- Use `Stock` or a preset labeled **`Android 10 (Match)`** in `DevicePickerActivity` so the spoofed Android release matches Android 10 (`SDK 29`).

---

## Repository Contents

- `screenshots/`: 12 live hardware screenshots captured on Redmi Note 7 (`lavender`).
- `patches/`: Reference unified diffs exported from the `lavender` build tree (`device_xiaomi_lavender.patch`, `kernel_lavender_v38.patch`, `frameworks_v38_display_location.patch`).
- `scripts/`: `apply_v38_grab_stealth.py` patch script for v38 hardening.
- `Changelog.txt`: Full version history from `v35` through `v38`.
