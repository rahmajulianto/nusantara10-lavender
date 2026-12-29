# NusantaraProject 5.8 LTS (EOL) — Redmi Note 7 (`lavender`)

![Android 10](https://img.shields.io/badge/Android-10%20(API%2029)-3DDC84?style=flat-square&logo=android)
![Kernel 4.4.247](https://img.shields.io/badge/Kernel-4.4.247--perf%20%2316-orange?style=flat-square&logo=linux)
![BakaSU + SUSFS](https://img.shields.io/badge/BakaSU%2042701-SUSFS%20v2.4.0%20%2B%20BRENE-red?style=flat-square)
![SELinux Enforcing](https://img.shields.io/badge/SELinux-Enforcing-brightgreen?style=flat-square)
![ROM Stealth v39.4](https://img.shields.io/badge/ROM%20Stealth-v39.6%20Final-crimson?style=flat-square)

Custom build of **NusantaraProject 5.8 LTS (Android 10, Vanilla)** for **Xiaomi Redmi Note 7 (`lavender`, SDM660)** featuring **Christmas Edition MD3 UI**, **BakaSU 42701 + SUSFS v2.4.0 + native BRENE hardening**, **AlwaysStrong Play Integrity (native in Settings, zero Zygisk)**, **ROM Stealth v39.6 (Auto-Protect Apps)**, **App Profiles Multi-Profile Isolation**, and **Stealth GPS** rootless mock location.

---

## Latest Release: v38 + ROM Stealth v39.6 Final (30 Dec 2026)

- **GitHub Release**: [v38-v39.6-susfs240-brene-20261230](https://github.com/rahmajulianto/nusantara10-lavender/releases/tag/v38-v39.6-susfs240-brene-20261230)
- **ROM OTA ZIP**: [`Nusantara-EOL-lavender-30122026-v38-ROMStealth-v39.6-BakaSU42701-SUSFSv240-BRENE-Final.zip`](https://github.com/rahmajulianto/nusantara10-lavender/releases/download/v38-v39.6-susfs240-brene-20261230/Nusantara-EOL-lavender-30122026-v38-ROMStealth-v39.6-BakaSU42701-SUSFSv240-BRENE-Final.zip) (`980,084,242` bytes)
  - SHA-256: `c5654c5635936474002245fa9b5e63510b7a467482fffbb89a581eeced4b3dff`
- **GApps ZIP**: [`PixelGApps-Core-Q-lavender.zip`](https://github.com/rahmajulianto/nusantara10-lavender/releases/download/v38-v39.6-susfs240-brene-20261230/PixelGApps-Core-Q-lavender.zip) (`85,621,190` bytes)
  - SHA-256: `3df787912a00861d1be53e742b2f72de074f8aaee7671d5f383e263923f4eda8`
- **Kernel**: `Linux 4.4.247-perf #16 SMP PREEMPT` (`rahmajulianto/android_kernel_xiaomi_sdm660@e4b3c400`)
- **ROM Stealth Engine**: `rahmajulianto/rom-stealth@07eeced` (20/20 unit tests passing)
- **Porting Guide (Other Devices/ROMs)**: [PORTING_GUIDE.md](PORTING_GUIDE.md)

---

## Screenshots (Live on Redmi Note 7 `lavender` — v39.6 Final)

### Lockscreen, Home, App Drawer, Quick Settings & Volume Panel

| Lockscreen (Christmas Edition) | Homescreen | App Drawer (Stealth GPS Icon Restored) |
| :---: | :---: | :---: |
| ![Lockscreen](screenshots/01_lockscreen.png) | ![Homescreen](screenshots/02_homescreen.png) | ![App Drawer](screenshots/03_app_drawer.png) |

| Quick Settings | Volume Panel | Settings (Zero-Flicker Christmas MD3) |
| :---: | :---: | :---: |
| ![Quick Settings](screenshots/04_qs_panel.png) | ![Volume Panel](screenshots/05_volume_panel.png) | ![Settings](screenshots/06_settings.png) |

### About Phone MD3, Changelog, Nusantara Wings & ROM Stealth Suite

| About Phone (MD3 Redesign) | In-Settings Changelog (v39.4) | Nusantara Wings |
| :---: | :---: | :---: |
| ![About Phone](screenshots/07_about_phone.png) | ![Changelog](screenshots/08_changelog.png) | ![Nusantara Wings](screenshots/09_nusantara_wings.png) |

| ROM Stealth + Auto-Protect Apps | AlwaysStrong Play Integrity | App Profiles (Multi-Profile) |
| :---: | :---: | :---: |
| ![ROM Stealth](screenshots/10_rom_stealth.png) | ![AlwaysStrong](screenshots/11_alwaysstrong.png) | ![App Profiles](screenshots/12_app_profiles.png) |

### Stealth GPS & Live Integrity / Environment Detectors

| Stealth GPS (Rootless Mock) | Honeypot Detector v2.6.1 (TEE + VFS/Kernel PASS) | Duck Detector (0 Danger, Mount Clean) |
| :---: | :---: | :---: |
| ![Stealth GPS](screenshots/13_stealth_gps.png) | ![Honeypot Detector](screenshots/14_honeypot_v261.png) | ![Duck Detector](screenshots/15_duck_detector.png) |

---

## Detector Verification Summary (Live on `lavender`, Kernel `#16`)

| Detector | Version | Verified Result | Technical Notes |
| :--- | :--- | :--- | :--- |
| **Honeypot Detector** | `v2.6.1` | `Attest/TEE: PASS (0/100)`<br>`VFS/Kernel: PASS (0/100)` | `NATIVE_GREEN` Google Official Hardware Root (`TEE v3/4`, `VERIFIED`, `Locked`, `5L DER OK`, `SOTER HEALTHY`). All VFS/Kernel probes (`[C5]`, `[B6]` x2, `[B14]`, `[D1..D6]`, `[C1..C9]`) pass 0/100. Only `[B3]` (`bionic_atexit_audit`) and `[B2]` (`isolated_linker_alloc`) fire due to Android 11+ Bionic struct-layout assumptions in the detector against untouched stock AOSP 10 (`API 29`) `libc`/`linker64`. |
| **Duck Detector** | `2026.12.29-9ab8db823611` | `0 Danger · 1 Warning · 22 Ready` | `Mount` clean (no `shared:24` peer-group gap), `Procfs child atime` (`FindSulist`) `0/25` (Below threshold). Remaining single warning is the non-conclusive `Supercall key-length timing ratio` supporting heuristic on Linux 4.4. |

---

## Tested Application Compatibility Matrix (Live on `lavender`, v39.6 Final)

> **Scope note:** Every row below was tested live on Redmi Note 7 (`lavender`, `Android 10`, Kernel `4.4.247-perf #16`, `SELinux Enforcing`) with cold launch + 9-22s detector dwell time and Activity/UI verification. **"Berjalan"** confirms the app clears its startup RASP/integrity checks and reaches its real interactive Home, Onboarding, or Login screen with 0 blocker dialogs and 0 process crashes. End-to-end authenticated OTP/PIN/payment transactions require live user credentials and are not automated.

### Banking & E-Wallet Applications

| Application | Package Name | Tested Version | Status (Live) | Verified Screen / Notes |
| :--- | :--- | :--- | :---: | :--- |
| **BRImo** | `id.co.bri.brimo` | `2.104.0` | **Berjalan** | Lolos Promon SHIELD & APSE, masuk ke `AskActivity` (Daftar Sekarang / Masuk), 0 crash. |
| **Qita by BRI** | `id.co.bri.brimons` | `3.10.0` | **Berjalan** | Lolos startup tanpa crash/blocker. |
| **Livin' by Mandiri** | `id.bmri.livin` | `3.10.0` | **Berjalan** | Lolos Promon SHIELD & AppZygote, masuk ke `MainActivity` (Buka Tabungan / Login), 0 crash. |
| **Livin' Merchant** | `id.bmri.livinmerchant` | `1.6.1` | **Berjalan** | Masuk ke `BaseCompanyOnboardingActivity` (Daftar / Masuk), 0 crash. |
| **SeaBank** | `id.co.bankbkemobile.digitalbank` | `3.58.0` | **Berjalan** | Masuk ke layar Get Started / Login / Sign Up with Shopee, 0 crash. |
| **neobank** | `com.bnc.finance` | `3.7.51` | **Berjalan** | Masuk penuh ke `MainActivity` (beranda & personal account), 0 crash. |
| **GoPay** | `com.gojek.gopay` | `2.26.1` | **Berjalan** | Masuk penuh ke `MainActivity` beranda aktif (saldo, QRIS, transfer), 0 crash. |
| **ShopeePay** | `com.shopeepay.id` | `1.69.08` | **Berjalan** | Masuk penuh ke `HomeActivity_` (Top Up, Transfer, QRIS, SPayLater), 0 AntiScam blocker. |
| **DANA** | `id.dana` | `2.156.1` | **Berjalan** | Masuk ke `OnboardingV2Activity` (input nomor telepon +62), 0 blocker. |
| **OVO** | `ovo.id` | `3.174.0` | **Berjalan** | Masuk ke `WelcomeActivity` (Solusi Cerdas Finansial), 0 blocker. |
| **LinkAja** | `com.telkom.mwallet` | `4.49.0` | **Berjalan** | Berjalan normal sampai dialog izin runtime, 0 blocker. |
| **OCTO Mobile (CIMB Niaga)** | `id.co.cimbniaga.mobile.android` | `3.7.0` | **Terblokir** | Memicu Zimperium zDefend `ThreatBlockerUIActivity` (`OCTO:0583_01`) ~15-20 detik setelah dibuka lalu menutup proses aplikasi. |

### E-Commerce, Retail & Telco Applications

| Application | Package Name | Tested Version | Status (Live) | Verified Screen / Notes |
| :--- | :--- | :--- | :---: | :--- |
| **Shopee** | `com.shopee.id` | `3.88.15` | **Berjalan** | Lolos `SHPSSDK` startup, masuk ke onboarding/beranda (`HomeActivity`), 0 crash & 0 AntiScam blocker. |
| **Tokopedia** | `com.tokopedia.tkpd` | `45.4.15` | **Berjalan** | Lolos ByteDance `libmetasec_ov.so` / `liboecsec_ov.so` / `libapplog_rust.so`, masuk penuh ke feed beranda & tombol Masuk. |
| **Lazada** | `com.lazada.android` | `8.13.0` | **Berjalan** | Masuk ke `LazLoginActivity` (Login Google/FB/LINE/Nomor HP), 0 crash. |
| **Alfagift** | `com.alfamart.alfagift` | `4.58.0` | **Berjalan** | Masuk ke `OnboardingActivity` (Masuk/Daftar), 0 crash. |
| **Klik Indomaret** | `com.indomaret.klikindomaret` | `2612101` | **Berjalan** | Masuk ke layar onboarding (Gabung Sekarang / Lewati), 0 crash. |
| **Indomaret Poinku** | `mypoin.indomaret.android` | `3.47.1` | **Berjalan** | Masuk ke `OnboardingActivity` (Daftar / Masuk), 0 crash. |
| **Kopi Kenangan** | `com.kopikenangan` | `126.12.17` | **Berjalan** | Startup bersih tanpa crash/blocker. |
| **MyTelkomsel** | `com.telkomsel.telkomselcm` | `9.4.1` | **Berjalan** | Masuk ke layar Izin & Pengaturan, 0 crash. |

---

## Multi-Profile (`App Profiles & Privacy`) Architecture & Leak Audit

Multi-Profile di ROM Stealth (`com.android.stealthprofiles` + daemon rootless `sys_cfg_sync`/`sys_cfg_ctl` domain `u:r:sys_cfg_sync:s0` + `StealthProfileHook` + `libmediandk.so` + `mm/rom_stealth_prop.c`) memungkinkan **1 aplikasi memiliki banyak profil akun terisolasi penuh** tanpa aplikasi cloner pihak ketiga.

### 1. Cara Kerja Pertukaran Profil (`cmd_switch`)
Saat pengguna berpindah dari Profil A ke Profil B:
1. Aplikasi target dihentikan (`am force-stop`), lalu mode pesawat diaktifkan sementara (`airplane_on` / `airplane_off`) untuk merotasi IP jaringan seluler.
2. **Atomic Data Swap (Non-Destruktif)**: seluruh direktori `/data/data/<pkg>`, `/data/user_de/0/<pkg>`, dan `/sdcard/Android/data/<pkg>` dipindahkan secara atomik ke penyimpanan terisolasi per profil di `/data/misc/stealth_profiles/<pkg>/<profile>/`.
3. **AndroidKeyStore Swap**: kunci per-UID di `/data/misc/keystore/user_0/<uid>_*` (Keystore 1.0) dan SQLite `/data/misc/keystore/persistent.sqlite` (Keystore 2.0) ikut diekspor dan ditukar per profil.
4. **Hidden External Dotfiles Swap (`swap_sdcard_hidden`)**: file jejak persisten lintas instalasi di `/sdcard/` (termasuk `/Download`, `/Documents`, `/Pictures`, `/DCIM`) otomatis dipindahkan per profil.
5. **Identity & Kernel Sync**: `settings_ssaid.xml`, `.stealth_profile.conf`, `.stealth_sprop` (shadow `prop_area`), dan `/proc/stealth_uid_map` langsung diperbarui sebelum aplikasi dijalankan kembali.

### 2. Audit Kebocoran Multi-Profile (25+ Vektor Terisolasi vs Batas Hardware)

| Kategori | Vektor / Sumber Data | Status Isolasi | Mekanisme Implementasi |
| :--- | :--- | :---: | :--- |
| **Penyimpanan & Kunci** | `/data/data/<pkg>`, `/data/user_de/0/<pkg>`, `/sdcard/Android/data/<pkg>` | **Terisolasi per Profil** | Atomic move + pemulihan `chown`/`SELinux context` di `sys_cfg_ctl`. |
| **Penyimpanan Tersembunyi** | `.snssdk*`, `*snssdk_openudid*`, `*clientudid*`, `.bytedance*`, `.com.ss.*`, `.tt_*`, `.utdid*`, `.DataStorage`, `.UTSystemConfig`, `.turing*`, `.cuid*`, `.umeng*`, `.push_deviceid` | **Terisolasi per Profil** | `swap_sdcard_hidden()` di `sys_cfg_ctl` + opsi `STORAGE_ISOLATION=1` (pencabutan izin storage eksternal). |
| **Android KeyStore** | `/data/misc/keystore/user_0/<uid>_*` & `persistent.sqlite` | **Terisolasi per Profil** | `swap_keystore_for_uid()` di `sys_cfg_ctl`. |
| **OS & Google IDs** | `ANDROID_ID` (SSAID), `GAID`, `AppSetID`, `GSF android_id`, `boot_count`, `Phenotype_boot_count` | **Terisolasi per Profil** | `update_os_ssaid()` + `SettingsProvider` + `StealthProfileHook` (Binder `IAppSetIdCallback` & GSF cursor). |
| **DRM Widevine** | Java `MediaDrm` & Native NDK `AMediaDrm_getPropertyByteArray("deviceUniqueId")` | **Terisolasi per Profil** | `StealthProfileHook` + `frameworks/av/media/ndk/NdkMediaDrm.cpp` (`libmediandk.so` 64-bit & 32-bit, SHA-256 identik bit-for-bit). |
| **Build & System Props** | `Build.*`, `ro.product.*`, `ro.build.*`, `ro.serialno`, `ro.boot.serialno`, `/dev/__properties__/*` | **Terisolasi per Profil** | Zero-hole shadow `prop_area` trie di kernel (`mm/rom_stealth_prop.c`) + `StealthProfileHook`. |
| **Kernel Hardware/Proc** | `/sys/devices/soc0/serial_number`, `/proc/sys/kernel/random/boot_id`, `/proc/uptime`, `CLOCK_BOOTTIME`, `/proc/cpuinfo` Hardware, `/proc/meminfo`, `statfs` | **Terisolasi per Profil** | `/proc/stealth_uid_map` per UID di `mm/rom_stealth_prop.c` + hook `fs/proc/*` & `fs/statfs.c`. |
| **Jaringan & MAC** | Wi-Fi MAC (`WifiInfo`, `ioctl SIOCGIFHWADDR`, `/sys/class/net/*/address`, Netlink `RTM_GETLINK`), SSID/BSSID, `/proc/net/arp`, Bluetooth MAC/Name | **Terisolasi per Profil** | `stealth_lookup_net_mac()` di `net/core/{rtnetlink,net-sysfs,dev_ioctl}.c` + `net/ipv4/arp.c` + `StealthProfileHook`. |
| **Telephony** | IMEI0/IMEI1 (valid Luhn), IMSI, ICCID, nomor SIM, `ro.ril.miui.imei*` | **Terisolasi per Profil** | `StealthProfileHook` + `sys_cfg_ctl` `.stealth_sprop`. |
| **Lintas Aplikasi & UI** | Clipboard (`READ_CLIPBOARD`), Akun Google/ByteDance (`AccountManager`), `CustomTabs`, Sensor Vendor, Virtual Display | **Terisolasi per Profil** | `appops ignore` + local-only clip, `filterAccounts()`, `DisplayManager` filter, `getSpoofedSensorVendor()`. |
| **Artefak Internal Stealth** | `.stealth_profile.conf`, `.stealth_sprop`, `stealth_profiles`, `stealth_uid_map`, `StealthBackups` | **Tersembunyi (Zero Leak)** | Disaring langsung di `rom_stealth_is_hidden_dirent()` (`fs/readdir.c`) dan `rom_stealth_is_blocked_name()` (`fs/open.c`). |
| **GPU Fisik** | `GLES20.glGetString` / Vulkan (`Adreno (TM) 512`) | **Dibagi (Hardware Asli)** | Tidak di-spoof per profil agar tidak memicu inkonsistensi rendering/GPU. Gunakan preset `Stock` atau `Android 10 (Match)` untuk konsistensi maksimal. |
| **Hardware TEE Root** | Keystore TEE Root Certificate & RKP Chain (`NATIVE_GREEN`) | **Dibagi (Hardware Asli)** | Sengaja dipertahankan asli (bukan fake software key per profil) agar lolos hardware attestation `A2`/`A7`/`A8`. |
| **Kamera & Layar Fisik** | Spesifikasi `Camera2` & resolusi layar fisik (`1080x2340`) | **Dibagi (Hardware Asli)** | Konstanta perangkat keras fisik `lavender`. |
| **IP Wi-Fi & Lokasi** | IP publik Wi-Fi / ISP & koordinat GPS | **Eksternal** | IP seluler dirotasi otomatis via toggle Airplane Mode saat switch profil; IP Wi-Fi memerlukan VPN/proxy terpisah; lokasi GPS memakai **Stealth GPS** (zero real-location leak). |

---

## Cakupan Perlindungan Khusus Shopee, ShopeePay & Tokopedia

| Target & SDK Utama | Vektor Deteksi / Fingerprint yang Diaudit | Implementasi di ROM Stealth v39.4 |
| :--- | :--- | :--- |
| **Shopee (`v3.88.15`) & ShopeePay (`v1.69.08`)**<br>`libshpssdk.so` (`v500`/`v493`), `libshpssdk_bank.so`, `libtoolChecker.so`, `Aloeswood` | • Native `AMediaDrm_getPropertyByteArray("deviceUniqueId")`<br>• `Settings.Global` `boot_count` & `Phenotype_boot_count`<br>• `getNetLinkMac` (Netlink `RTM_GETLINK`) & `WifiInfo`<br>• `ro.boot.veritymode`, `ro.secureboot.lockstate`, `ro.boot.realme.*`<br>• `/sys/fs/selinux/ss/sidtab_hash_stats`, `/sdcard/{Fox,TWRP,XBackup,data/com.termux,Download/magisk*}`, `/data/misc/edxp`, `/data/system/{taichi,thanos}`, `/system/xposed.prop`<br>• `AppZygote` & `isolatedProcess` (`:wvvvuvww`) cross-view check<br>• `AntiScamActivity` sideload & screen sharing check | • Hook `NdkMediaDrm.cpp` (`libmediandk.so` 64+32 bit) sinkron dengan Java `MediaDrm`<br>• `StealthProfileHook` + `SettingsProvider` (uncacheable per-profile `boot_count`)<br>• `net/core/rtnetlink.c` + `net-sysfs.c` + `dev_ioctl.c` per-UID MAC<br>• Normalisasi lockstate props di `mm/rom_stealth_prop.c` & penyembunyian `ro.boot.realme.*` di profil non-Realme<br>• Pemblokiran path VFS/dirent di `mm/rom_stealth_prop.c` + SUSFS v2.4.0<br>• Konsistensi view `AppZygote` (Honeypot `[D1]`/`[D2]` PASS)<br>• Auto-Protect Hide App List + installer spoofing (`com.android.vending`) |
| **Tokopedia (`v45.4.15`)**<br>ByteDance stack: `libmetasec_ov.so`, `liboecsec_ov.so`, `libpipo-security-sdk.so`, `libavocadoguard.so`, `libapplog_rust.so`, `liblynxsecurity.so` | • Dotfile UDID eksternal (`.snssdk*`, `*snssdk_openudid*`, `*clientudid*`, `.bytedance*`, `.com.ss.*`, `.tt_*`, `.push_deviceid`)<br>• Cross-app `AccountManager` (`bytedance` / `zhiliaoapp`)<br>• `AMediaDrm` Widevine + `SSAID` + `GAID` + `AppSetID` + `GSF`<br>• `/proc/sys/kernel/random/boot_id`, `/proc/uptime`, `/sys/devices/soc0/serial_number`, `statfs`, `meminfo`, `cpuinfo`<br>• Raw `SVC #0` `xattr` / `inotify_add_watch` / `/proc/net/{unix,tcp,tcp6}` / `sysinfo` / `/proc/%d/attr/prev` | • Pertukaran otomatis dotfile ByteDance di `sys_cfg_ctl` (`HIDDEN_PATS` + `swap_sdcard_hidden`)<br>• Penyaringan akun `bytedance`/`zhiliaoapp` di `StealthProfileHook.filterAccounts()`<br>• Isolasi penuh seluruh ID OS/Google/DRM per profil<br>• Isolasi kernel per-UID via `/proc/stealth_uid_map`<br>• Penyaringan kernel raw `SVC #0` di `fs/xattr.c`, `inotify_user.c`, `af_unix.c`, `tcp_ipv4.c`, `tcp_ipv6.c`, `kernel/sys.c`, dan `fs/proc/base.c`<br>• **v39.5**: penutupan differential `errno`-oracle `mknodat`/`unlinkat` (`liboecsec_ov.so`) di `fs/namei.c`, isolasi inode per-UID bijektif `rom_stealth_adjust_inode` (`libbd-install.so` `JNIUtils.getInInfos`) lintas `fs/stat.c` + `fs/readdir.c` + `fs/proc/task_mmu.c`, serta isolasi `DhcpInfo`, `PowerProfile` `battery.capacity`, dan `BatteryManager` charge counter per profil (`CameraManager`, `AudioManager.getStreamVolume`, dan sensor gerak real-time tetap dibiarkan asli agar QRIS/kamera/audio tetap stabil; `/proc/gpuinfo` tidak ada di kernel `lavender`) |

| **Grab (`v5.438.0` GMS / `5.438.200` HMS)**<br>`libpsec.so`, `libCredolabNative.so`, `libsafexEx.so` | • `/sys/class/block/mmcblk*/device/cid` (eMMC/SD CID)<br>• `/sys/class/block/loop*/loop/backing_file`<br>• Credolab port `27047` & root/APatch/EdXposed/SuperSU/BstSharedFolder probes<br>• Public residue `/sdcard/Pictures/GrabQRCode-*.png`, `/sdcard/saved/`, `/sdcard/Android/{media,obb}`<br>• `AccountManager` & Google Auto Backup (`tpc_sp.xml`) & cross-app `ContentProvider` | • **v39.6**: isolasi 128-bit CID per-UID di `drivers/mmc/core/{mmc,sd}.c`, sanitasi `loop/backing_file` di `drivers/block/loop.c`, pemblokiran port `27047` & path Credolab/Grab/SafeX di `mm/rom_stealth_prop.c`<br>• Penyembunyian filename residu `/sdcard/Download` (ROM/Keybox/Detector) khusus aplikasi HideAppList<br>• Namespacing per-profil `AccountManager.getUserData/setUserData`, pemblokiran cross-app `ContentProvider`, pengecualian Google Auto Backup di `AppBackupUtils`, serta swap `/sdcard/Android/{media,obb}` + residu publik + `sys_cfg_ctl deep-clean` |

---

## Installation & Update Guide

> **Penting:** Build ini adalah **Vanilla** (tanpa `addon.d` demi kebersihan stealth). Selalu flash ulang `PixelGApps-Core-Q-lavender.zip` langsung setelah flash ROM, dan **selalu gunakan Custom Recovery (TWRP / OrangeFox)**.

### Dirty Flash (Update dari v38 / v39.x, Data & Profil Tetap Aman)

1. Salin `Nusantara-EOL-lavender-30122026-v38-ROMStealth-v39.6-BakaSU42701-SUSFSv240-BRENE-Final.zip` dan `PixelGApps-Core-Q-lavender.zip` ke `/sdcard/`.
2. Masuk ke **TWRP / OrangeFox Recovery**.
3. **Jangan wipe Data.**
4. Flash `Nusantara-EOL-lavender-30122026-v38-ROMStealth-v39.6-BakaSU42701-SUSFSv240-BRENE-Final.zip`.
5. Langsung flash `PixelGApps-Core-Q-lavender.zip` tanpa reboot di antara keduanya.
6. Wipe **Dalvik / ART Cache** dan **Cache** saja.
7. **Reboot System.**

### Clean Flash (Dari ROM Lain)

1. Masuk ke **TWRP / OrangeFox Recovery**.
2. Wipe **Dalvik / ART Cache**, **Cache**, **System**, **Vendor**, dan **Data**.
3. Flash `Nusantara-EOL-lavender-30122026-v38-ROMStealth-v39.6-BakaSU42701-SUSFSv240-BRENE-Final.zip`.
4. Flash `PixelGApps-Core-Q-lavender.zip`.
5. **Format Data** (`yes`) jika berpindah dari ROM terenkripsi (build ini mempertahankan `/data` decrypted lewat `encryptable=footer`).
6. **Reboot System.**

### Rekomendasi Pengaturan `ROM Stealth` & `App Profiles`
- Biarkan **Auto-Protect All User Apps** dalam posisi **ON** (aktif otomatis untuk seluruh aplikasi lama maupun baru terpasang).
- Di **App Profiles & Privacy**, gunakan profil `Stock` atau preset bertanda **`Android 10 (Match)`** agar versi Android dan GPU tetap konsisten dengan `lavender` (`SDK 29`).

---

## Repository Contents

- `screenshots/`: 15 live hardware screenshots terbaru dari Redmi Note 7 (`lavender`, v39.6 Final).
- `patches/`: Reference diffs dan sumber patch dari `v38` hingga `v39_4_final/`.
- `scripts/`: Script patching & otomasi build.
- `PORTING_GUIDE.md`: Panduan porting ROM Stealth ke perangkat / basis ROM lain.
- `Changelog.txt`: Riwayat pembaruan lengkap dalam format kartu v38 (`/system/etc/Changelog.txt`).
