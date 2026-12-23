#!/usr/bin/env bash
# Tests and builds rockit.apk with the Android SDK tools only (Windows, Git Bash).
# Override ANDROID_HOME, JAVA_HOME or KEYSTORE if yours are somewhere else.
set -euo pipefail
cd "$(dirname "$0")"
export MSYS2_ARG_CONV_EXCL="*"  # Keep Git Bash from rewriting Windows path lists.
SDK="$(cygpath -m "${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}")"
JB="${JAVA_HOME:-}"; JB="${JB//\\//}/bin"
[ -x "$JB/javac.exe" ] || JB="C:/Program Files/Android/Android Studio/jbr/bin"
KEYSTORE="${KEYSTORE:-$(cygpath -m "$USERPROFILE")/.android/rockit.keystore}"  # Password in the file next to it, ending in .pass
if [ -f "$KEYSTORE" ]; then PASS="file:$KEYSTORE.pass"; else
  echo "No release key found, signing with the debug key"
  KEYSTORE="$(cygpath -m "$USERPROFILE")/.android/debug.keystore"; PASS="pass:android"
fi
BT="$SDK/build-tools/37.0.0"; AJ="$SDK/platforms/android-36/android.jar"
rm -rf out rockit.apk; mkdir -p out/gen out/cls out/test out/dex
"$BT/aapt2.exe" compile --dir res -o out/res.zip
"$BT/aapt2.exe" link -I "$AJ" --manifest AndroidManifest.xml --java out/gen -o out/base.apk out/res.zip
"$JB/javac.exe" -nowarn --release 17 -cp "$AJ" -d out/cls $(find src out/gen -name '*.java')
"$JB/javac.exe" -nowarn --release 17 -cp "out/cls;$AJ" -d out/test $(find test -name '*.java')
"$JB/java.exe" -cp "out/cls;out/test;$AJ" app.rockit.Tests
"$JB/java.exe" -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 34 --lib "$AJ" --output out/dex $(find out/cls -name '*.class')
cp out/base.apk out/u.apk; (cd out/dex && "$JB/jar.exe" uf ../u.apk classes.dex)
"$BT/zipalign.exe" -f 4 out/u.apk out/a.apk
"$JB/java.exe" -jar "$BT/lib/apksigner.jar" sign --ks "$KEYSTORE" --ks-pass "$PASS" --out rockit.apk out/a.apk
"$JB/java.exe" -jar "$BT/lib/apksigner.jar" verify rockit.apk && ls -l rockit.apk
