#!/bin/bash
set -e
cd "$(dirname "$0")"
AJ=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf obj build gen
mkdir -p obj build gen
aapt package -f -m -J gen -M AndroidManifest.xml -S res -I "$AJ" >/dev/null
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -d obj $(find src gen -name '*.java')
java -cp /tmp/buildtools/r8.jar com.android.tools.r8.D8 --release --min-api 23 --lib "$AJ" --output build $(find obj -name '*.class')
aapt package -f -M AndroidManifest.xml -S res -I "$AJ" -F build/unsigned.apk
python3 - <<'PY'
import zipfile
with zipfile.ZipFile('build/unsigned.apk','a',zipfile.ZIP_DEFLATED) as z:
    z.write('build/classes.dex','classes.dex')
PY
zipalign -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=UserPicker" >/dev/null 2>&1
fi
apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --ks-key-alias debug --out UserPicker.apk build/aligned.apk
echo "built: $(pwd)/UserPicker.apk"
