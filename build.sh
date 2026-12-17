#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK_ROOT="${SDK_ROOT:-/opt/homebrew/share/android-commandlinetools}"
BT="$SDK_ROOT/build-tools/${BT_VER:-37.0.0}"
PLAT="$SDK_ROOT/platforms/android-37.2"
SDK="$PLAT/android.jar"
B="$PWD/build/compile"
OUT="dist/AirBuds-1.0-beta.5-unsigned.apk"
[ -f "$SDK" ] && [ -x "$BT/apksigner" ] || { echo "Android SDK not found"; exit 1; }
mkdir -p build dist
if [[ -L "$B" || -L "$PWD/build" || -L dist ]]; then exit 1; fi
if [ -e "$B" ]; then
    last=$(mktemp -d "$PWD/build/previous.XXXXXX")
    mv "$B" "$last/compile"
fi
mkdir -p "$B"/{gen,classes,dex,test}
"$BT/aapt2" compile --dir res -o "$B/res.zip"
"$BT/aapt2" link -I "$SDK" -o "$B/base.apk" --manifest AndroidManifest.xml -A assets --java "$B/gen" "$B/res.zip"
find src "$B/gen" -name '*.java' | LC_ALL=C sort | sed -e 's/^/"/' -e 's/$/"/' > "$B/sources.txt"
javac -encoding UTF-8 -Xlint:-options -source 8 -target 8 -cp "$SDK" -d "$B/classes" @"$B/sources.txt"
javac -encoding UTF-8 -cp "$B/classes:$SDK" -d "$B/test" tests/Checks.java
java -ea -cp "$B/classes:$B/test:$SDK" kr.hiddentech.airbuds.Checks
jar cf "$B/app.jar" -C "$B/classes" .
"$BT/d8" --release --min-api 31 --lib "$SDK" --output "$B/dex" "$B/app.jar"
(cd "$B/dex"; zip -q "$B/base.apk" classes*.dex)
"$BT/zipalign" -f 4 "$B/base.apk" "$B/aligned.apk"
cp "$B/aligned.apk" "$OUT"
"$BT/zipalign" -c 4 "$OUT"
"$BT/aapt" dump badging "$OUT" | sed -n '1p'
printf 'Unsigned QA build: %s\n' "$OUT"
