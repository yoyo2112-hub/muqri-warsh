#!/usr/bin/env bash
# Builds the signed APK, with the Android SDK's own tools only (aapt2, javac, d8, zipalign, apksigner):
# no Gradle, no network at build time, so the build is the same on any machine that has the SDK.
#
#   ANDROID_SDK=/path/to/sdk ./build.sh
#
# The app's files come from ../client/dist (build it first: cd ../client && npm install && npm run build).
set -euo pipefail

SDK=${ANDROID_SDK:-$HOME/toolchain/sdk}
BT=${BUILD_TOOLS:-$SDK/bt/android-16}
ANDROID_JAR=${ANDROID_JAR:-$SDK/plat/android-36/android.jar}
JAVAC=${JAVAC:-javac}
VERSION_CODE=${VERSION_CODE:-1}
VERSION_NAME=${VERSION_NAME:-1.0.0}
KS=${KEYSTORE:-$PWD/keystore/muqriwarsh.jks}
KS_PASS=${KS_PASS:-muqriwarsh}
KS_ALIAS=${KS_ALIAS:-muqri}

HERE=$(cd "$(dirname "$0")" && pwd)
cd "$HERE"
OUT=$HERE/build
APP=$HERE/../client/dist

[ -f "$ANDROID_JAR" ] || { echo "missing $ANDROID_JAR (set ANDROID_JAR)"; exit 1; }
[ -d "$APP" ] || { echo "missing $APP: build the client first"; exit 1; }

rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

# 1. the app's own files, into the APK's assets
rm -rf assets
mkdir -p assets/www
cp -a "$APP"/. assets/www/

# 2. resources
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"

# 3. manifest, resources and assets into an unsigned APK, plus the R class
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  -A assets \
  --java "$OUT/gen" \
  --min-sdk-version 24 \
  --target-sdk-version 34 \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME" \
  "$OUT/res.zip"

# 4. the Java
"$JAVAC" -encoding UTF-8 -source 11 -target 11 -nowarn \
  -classpath "$ANDROID_JAR" \
  -d "$OUT/classes" \
  $(find java "$OUT/gen" -name '*.java')

# 5. bytecode -> dex, dex into the APK
"$BT/d8" --lib "$ANDROID_JAR" --min-api 24 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q -X "$OUT/base.apk" classes.dex)

# 6. align, then sign (v1+v2+v3): Android only installs an update over the same key
"$BT/zipalign" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign \
  --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --ks-key-alias "$KS_ALIAS" \
  --out "$OUT/muqriwarsh-$VERSION_NAME.apk" \
  "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/muqriwarsh-$VERSION_NAME.apk"

ls -l "$OUT/muqriwarsh-$VERSION_NAME.apk"
echo "built: $OUT/muqriwarsh-$VERSION_NAME.apk"
