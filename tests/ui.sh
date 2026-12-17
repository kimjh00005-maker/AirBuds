#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
B="$PWD/build/runtime"
if [[ "${TEST_API:-35}" = 37 ]]; then B="${B}17"; fi
T="$B/test"
[ -d "$B/lib" ] && [ -n "$(find "$B" -maxdepth 1 -name 'android-all*.jar')" ] || tests/prepare.sh
mkdir -p "$T/com/android/tools/test_config" "$B/output" "$B/tmp"
cat > "$T/com/android/tools/test_config.properties" <<PROPS
android_merged_manifest=$PWD/AndroidManifest.xml
android_resource_apk=${RESOURCE_APK:-$PWD/build/compile/aligned.apk}
android_merged_resources=$PWD/res
android_merged_assets=$PWD/assets
android_custom_package=kr.hiddentech.airbuds
PROPS
CP="$T:build/compile/classes:$B/lib/*"
SDK="/opt/homebrew/share/android-commandlinetools/platforms/android-37.2/android.jar"
mkdir -p "$B/spec"
sed -e "s/sdk=35/sdk=${TEST_API:-35}/g" -e "s@build/runtime/output@$B/output@g" tests/OnboardingTest.java >"$B/spec/OnboardingTest.java"
javac -proc:none -cp "$CP:$B/*:$SDK" -d "$T" "$B/spec/OnboardingTest.java" tests/Sim.java tests/Player.java
java -Djava.awt.headless=true -Djava.io.tmpdir="$B/tmp" -Drobolectric.offline=true -Drobolectric.dependency.dir="$B" -Xmx680m -cp "$CP:$B/*" org.junit.runner.JUnitCore kr.hiddentech.airbuds.OnboardingTest
