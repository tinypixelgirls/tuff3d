#!/usr/bin/env bash
# Builds BeerMe.apk with nothing but a JDK and the Debian/Ubuntu Android packages:
#   sudo apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
# (No Gradle, no Android Studio.)
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
DX=$(command -v dalvik-exchange || command -v dx)
OUT=build

rm -rf "$OUT"
mkdir -p "$OUT/classes"

echo "== javac"
javac -source 8 -target 8 -encoding UTF-8 -Xlint:-options -nowarn \
    -bootclasspath "$ANDROID_JAR" -d "$OUT/classes" $(find src -name '*.java')

echo "== dex"
"$DX" --dex --output="$OUT/classes.dex" "$OUT/classes"

echo "== aapt"
aapt package -f -0 arsc -M AndroidManifest.xml -S res -I "$ANDROID_JAR" -F "$OUT/unsigned.apk"
(cd "$OUT" && aapt add unsigned.apk classes.dex >/dev/null)

echo "== zipalign + sign"
if [ ! -f debug.keystore ]; then
    keytool -genkeypair -keystore debug.keystore -alias beerme -keyalg RSA -keysize 2048 -validity 20000 \
        -storepass android -keypass android -dname "CN=Beer Me Debug" >/dev/null
fi
zipalign -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
apksigner sign --v4-signing-enabled false --ks debug.keystore --ks-key-alias beerme --ks-pass pass:android --key-pass pass:android \
    --out BeerMe.apk "$OUT/aligned.apk"
apksigner verify BeerMe.apk
echo "== done: $(pwd)/BeerMe.apk ($(du -h BeerMe.apk | cut -f1))"
