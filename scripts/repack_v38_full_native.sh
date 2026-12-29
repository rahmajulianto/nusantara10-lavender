#!/usr/bin/env bash
set -eo pipefail
export BASH_ENV=/dev/null
export JAVA_TOOL_OPTIONS=""

cd ~/v38_repack
NAD=/serverhive4/labubuwashere/nad10
HOST=$NAD/out/host/linux-x86
JAVA9=$NAD/prebuilts/jdk/jdk9/linux-x86/bin/java
TMP=~/v38_repack/tmp
mkdir -p "$TMP"
export TMPDIR="$TMP"
export _JAVA_OPTIONS="-Djava.io.tmpdir=$TMP"
export PATH=$NAD/prebuilts/build-tools/path/linux-x86:$NAD/out/soong/host/linux-x86/bin:$HOST/bin:$PATH

PIMG=unpacked/system_patched.img

echo "=== [1/3] UPDATE libc.so, libandroid_runtime.so, framework, boot/apex oat, Settings.apk ($(date)) ==="
python3 - << 'PY'
import glob, os, re, subprocess

nad = "/serverhive4/labubuwashere/nad10"
prod = f"{nad}/out/target/product/lavender/system"
pimg = "unpacked/system_patched.img"

updates = [
    # (host_path, img_dir, img_name, selinux)
    (f"{nad}/out/soong/.intermediates/bionic/libc/libc/android_arm64_armv8-a_core_shared_com.android.runtime.release/libc.so",
     "/system/apex/com.android.runtime.release/lib64/bionic", "libc.so", "u:object_r:system_lib_file:s0"),
    (f"{nad}/out/soong/.intermediates/bionic/libc/libc/android_arm_armv8-a_core_shared_com.android.runtime.release/libc.so",
     "/system/apex/com.android.runtime.release/lib/bionic", "libc.so", "u:object_r:system_lib_file:s0"),
    (f"{nad}/out/soong/.intermediates/frameworks/base/core/jni/libandroid_runtime/android_arm64_armv8-a_core_shared/libandroid_runtime.so",
     "/system/lib64", "libandroid_runtime.so", "u:object_r:system_lib_file:s0"),
    (f"{nad}/out/soong/.intermediates/frameworks/base/core/jni/libandroid_runtime/android_arm_armv8-a_core_shared/libandroid_runtime.so",
     "/system/lib", "libandroid_runtime.so", "u:object_r:system_lib_file:s0"),
    (f"{prod}/framework/framework.jar", "/system/framework", "framework.jar", "u:object_r:system_file:s0"),
    (f"{prod}/framework/services.jar", "/system/framework", "services.jar", "u:object_r:system_file:s0"),
    (f"{prod}/framework/boot.vdex", "/system/framework", "boot.vdex", "u:object_r:system_file:s0"),
    (f"{prod}/framework/apex.vdex", "/system/framework", "apex.vdex", "u:object_r:system_file:s0"),
    ("/serverhive4/labubuwashere/v38_repack/Settings_patched_native.apk",
     "/system/product/priv-app/Settings", "Settings.apk", "u:object_r:system_file:s0"),
    ("/serverhive4/labubuwashere/v38_repack/StealthProfiles_xmas.apk",
     "/system/priv-app/StealthProfiles", "StealthProfiles.apk", "u:object_r:system_file:s0"),
    (f"{nad}/out/soong/.intermediates/system/core/init/init_second_stage/android_arm64_armv8-a_core/init",
     "/system/bin", "init", "u:object_r:init_exec:s0"),
    (f"{prod}/bin/sys_cfg_ctl",
     "/system/bin", "sys_cfg_ctl", "u:object_r:system_file:s0"),
]

# Add all arm64 & arm boot*/apex* files and oat/arm64/services.*
for sub in ("framework/arm64", "framework/arm"):
    for fpath in sorted(glob.glob(f"{prod}/{sub}/*")):
        if os.path.isfile(fpath):
            updates.append((fpath, f"/system/{sub}", os.path.basename(fpath), "u:object_r:system_file:s0"))

for fpath in sorted(glob.glob(f"{prod}/framework/oat/arm64/services.*")):
    if os.path.isfile(fpath):
        updates.append((fpath, "/system/framework/oat/arm64", os.path.basename(fpath), "u:object_r:system_file:s0"))

# Only update files that exist on host
cmds = []
verified = []
for src, idir, iname, ctx in updates:
    if not os.path.isfile(src):
        print(f"SKIP_MISSING_HOST: {src}")
        continue
    cmds.append(f"cd {idir}")
    cmds.append(f"rm {iname}")
    cmds.append(f"write {src} {iname}")
    mode = "0100755" if idir == "/system/bin" else "0100644"
    gid = "2000" if idir == "/system/bin" else "0"
    cmds.append(f"sif {iname} mode {mode}")
    cmds.append(f"sif {iname} uid 0")
    cmds.append(f"sif {iname} gid {gid}")
    cmds.append(f"ea_set {iname} security.selinux {ctx}\\000")
    verified.append((src, f"{idir}/{iname}", ctx))

with open("debugfs_full_native.txt", "w") as f:
    for c in cmds:
        f.write(c + "\n")

subprocess.run(["debugfs", "-w", "-f", "debugfs_full_native.txt", pimg], check=True)

# Verify critical files size + SELinux context
critical = [
    "/system/apex/com.android.runtime.release/lib64/bionic/libc.so",
    "/system/apex/com.android.runtime.release/lib/bionic/libc.so",
    "/system/lib64/libandroid_runtime.so",
    "/system/lib/libandroid_runtime.so",
    "/system/framework/framework.jar",
    "/system/framework/arm64/boot-framework.oat",
    "/system/framework/oat/arm64/services.odex",
    "/system/product/priv-app/Settings/Settings.apk",
    "/system/priv-app/StealthProfiles/StealthProfiles.apk",
    "/system/bin/init",
]
src_map = {img_p: (src, ctx) for src, img_p, ctx in verified}
for img_p in critical:
    src, ctx = src_map[img_p]
    st = subprocess.run(["debugfs", "-R", f"stat {img_p}", pimg], capture_output=True, text=True).stdout
    ea = subprocess.run(["debugfs", "-R", f"ea_list {img_p}", pimg], capture_output=True, text=True).stdout
    m_sz = re.search(r"Size:\s+(\d+)\b", st)
    assert m_sz and int(m_sz.group(1)) == os.path.getsize(src), f"Size mismatch on {img_p}"
    assert f'"{ctx}\\000"' in ea, f"SELinux mismatch on {img_p}: {ea}"
print(f"ALL_{len(verified)}_FILES_UPDATED_AND_VERIFIED_OK")
PY
e2fsck -f -n "$PIMG"

echo "=== [2/3] CONVERT system_patched.img TO OTA v4 & BROTLI ($(date)) ==="
python3 - << 'PY'
import os
BS = 4096; CHUNK = 1024; zero_blk = b"\x00" * BS
pimg = "unpacked/system_patched.img"
sz = os.path.getsize(pimg); total_blocks = sz // BS
new_ranges, zero_ranges = [], []
with open(pimg, "rb") as f, open("unpacked/system_new.dat", "wb") as out:
    cur_kind, cur_start = None, 0
    for i in range(total_blocks):
        b = f.read(BS); is_zero = (b == zero_blk)
        if not is_zero: out.write(b)
        kind = "zero" if is_zero else "new"
        if kind != cur_kind:
            if cur_kind == "new": new_ranges.append((cur_start, i))
            elif cur_kind == "zero": zero_ranges.append((cur_start, i))
            cur_kind, cur_start = kind, i
    if cur_kind == "new": new_ranges.append((cur_start, total_blocks))
    elif cur_kind == "zero": zero_ranges.append((cur_start, total_blocks))
def emit_chunked(tl, cmd, ranges):
    buf, acc = [], 0
    for a, b in ranges:
        p = a
        while p < b:
            take = min(b - p, CHUNK - acc)
            buf.append((p, p + take)); p += take; acc += take
            if acc >= CHUNK:
                vals = [str(x) for pair in buf for x in pair]
                tl.write(f"{cmd} {len(vals)}," + ",".join(vals) + "\n")
                buf, acc = [], 0
    if buf:
        vals = [str(x) for pair in buf for x in pair]
        tl.write(f"{cmd} {len(vals)}," + ",".join(vals) + "\n")
orig_max = max(int(x) for line in open("unpacked/system.transfer.list").read().splitlines()[4:] if len(line.split()) >= 2 for x in line.split()[1].split(",")[1:])
all_max = max(total_blocks, orig_max)
new_cnt = sum(b - a for a, b in new_ranges)
with open("unpacked/system_new.transfer.list", "w") as tl:
    tl.write(f"4\n{new_cnt}\n0\n0\nerase 2,0,{all_max}\n")
    emit_chunked(tl, "new", new_ranges)
    emit_chunked(tl, "zero", zero_ranges)
print(f"IMG2SDAT_V4_OK new={new_cnt} zero={all_max-new_cnt}")
PY
brotli --quality=6 -f unpacked/system_new.dat -o unpacked/system_new.dat.br

echo "=== [3/3] PACK & SIGN FINAL ZIP ($(date)) ==="
STAGE_ZIP=~/v38_repack/zip_stage_final
OUT_ZIP=/var/www/html/labubuwashere/Nusantara-EOL-lavender-28122026-v38-ROMStealth-v39.1-AlwaysStrong-Final.zip
rm -rf "$STAGE_ZIP" "$OUT_ZIP" "$TMP/unsigned_final.zip"
mkdir -p "$STAGE_ZIP"
cp -a unpacked/META-INF "$STAGE_ZIP/"
cp -a unpacked/install "$STAGE_ZIP/"
cp -p unpacked/vendor_new.dat.br "$STAGE_ZIP/vendor.new.dat.br"
cp -p unpacked/vendor_new.transfer.list "$STAGE_ZIP/vendor.transfer.list"
cp -p unpacked/vendor.patch.dat "$STAGE_ZIP/"
cp -p unpacked/system.patch.dat "$STAGE_ZIP/"
cp -p unpacked/vbmeta.img "$STAGE_ZIP/"
cp -p unpacked/boot_patched_v3.img "$STAGE_ZIP/boot.img"
cp -p unpacked/system_new.dat.br "$STAGE_ZIP/system.new.dat.br"
cp -p unpacked/system_new.transfer.list "$STAGE_ZIP/system.transfer.list"
rm -f "$STAGE_ZIP/META-INF/MANIFEST.MF" "$STAGE_ZIP/META-INF/CERT.SF" "$STAGE_ZIP/META-INF/CERT.RSA"
(cd "$STAGE_ZIP" && zip -q -r0 "$TMP/unsigned_final.zip" .)
"$JAVA9" -Xmx2048m -Djava.library.path="$HOST/lib64" \
  -jar "$HOST/framework/signapk.jar" -w \
  "$NAD/vendor/nusantara/signing/keys/releasekey.x509.pem" \
  "$NAD/vendor/nusantara/signing/keys/releasekey.pk8" \
  "$TMP/unsigned_final.zip" "$OUT_ZIP"
unzip -t "$OUT_ZIP" | tail -n 5
ls -lh "$OUT_ZIP"
stat -c "OUT_ZIP_BYTES=%s" "$OUT_ZIP"
sha256sum "$OUT_ZIP"
echo "REPACK_V38_FULL_NATIVE_RC=0"
