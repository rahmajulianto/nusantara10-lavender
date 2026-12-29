#!/usr/bin/env bash
set -eo pipefail
export BASH_ENV=/dev/null
TMP=~/v38_repack/tmp
mkdir -p "$TMP"
export TMPDIR="$TMP"
export JAVA_TOOL_OPTIONS="-Djava.io.tmpdir=$TMP"
export _JAVA_OPTIONS="-Djava.io.tmpdir=$TMP"

NAD=/serverhive4/labubuwashere/nad10
SRC_DIR="$NAD/packages/apps/StealthProfiles/src/com/android/stealthprofiles"
WORK=~/v38_repack/stealthprofiles_work
OUT_APK=~/v38_repack/StealthProfiles_xmas.apk

D8=$NAD/out/soong/host/linux-x86/bin/d8
ZIPALIGN=$NAD/out/host/linux-x86/bin/zipalign
JAVAC=$NAD/prebuilts/jdk/jdk9/linux-x86/bin/javac
JAVA9=$NAD/prebuilts/jdk/jdk9/linux-x86/bin/java
HOST_LIB=$NAD/out/host/linux-x86/lib64
SIGNAPK=$NAD/out/host/linux-x86/framework/signapk.jar
ANDROID_JAR=$NAD/prebuilts/sdk/29/public/android.jar
FW_JAR=$NAD/out/target/common/obj/JAVA_LIBRARIES/framework_intermediates/classes-header.jar
PLAT_PEM=$NAD/vendor/nusantara/signing/keys/platform.x509.pem
PLAT_PK8=$NAD/vendor/nusantara/signing/keys/platform.pk8

rm -rf "$WORK" "$OUT_APK"
mkdir -p "$WORK/classes" "$WORK/dex"

# Extract original StealthProfiles.apk from orig v38 system.img
debugfs -R "dump /system/priv-app/StealthProfiles/StealthProfiles.apk $WORK/orig.apk" ~/v38_repack/unpacked/system.img
ls -lh "$WORK/orig.apk"

# Compile all StealthProfiles Java sources -> classes.dex
"$JAVAC" -source 1.8 -target 1.8 \
    -classpath "$FW_JAR:$ANDROID_JAR" \
    -d "$WORK/classes" \
    "$SRC_DIR"/*.java

"$D8" --min-api 29 \
    --lib "$FW_JAR" --lib "$ANDROID_JAR" \
    --output "$WORK/dex" \
    $(find "$WORK/classes" -name "*.class")

# Repack original APK with updated Christmas MD3 classes.dex
cp -p "$WORK/orig.apk" "$WORK/work.apk"
zip -qd "$WORK/work.apk" "META-INF/*" "classes.dex"
(cd "$WORK/dex" && zip -q "$WORK/work.apk" classes.dex)

"$ZIPALIGN" -f -p 4 "$WORK/work.apk" "$WORK/aligned.apk"
"$JAVA9" -Xmx1024m -Djava.library.path="$HOST_LIB" \
    -jar "$SIGNAPK" -a 4 "$PLAT_PEM" "$PLAT_PK8" \
    "$WORK/aligned.apk" "$OUT_APK"

"$ZIPALIGN" -c 4 "$OUT_APK"
ls -lh "$OUT_APK"
echo "BUILD_STEALTHPROFILES_XMAS_OK"
