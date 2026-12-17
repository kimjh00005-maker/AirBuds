#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
case "${TEST_API:-35}" in
  35) RT=runtime; ver=15-robolectric-12650502-i7 ;;
  37) RT=runtime17; ver=17-robolectric-16653203-i7 ;;
  *) exit 1 ;;
esac
mkdir -p build/$RT; cd build/$RT
touch settings.gradle
cp ../../tests/qa.gradle build.gradle
if [[ "$RT" == runtime17 ]]; then sed -i '' 's/4.14.1/4.18.1/g' build.gradle; fi
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export GRADLE_USER_HOME="$PWD/gradle-cache"
gradle="${GRADLE:-$(find "$HOME/.gradle/wrapper/dists" -name gradle -type f -path '*/bin/gradle'|head -1)}"
name=android-all-instrumented-$ver.jar
url=https://repo.maven.apache.org/maven2/org/robolectric/android-all-instrumented/$ver/$name
(
  if ! ([ -s "$name" ] && echo "$(curl -fsSL "$url.sha1")  $name" | shasum -a 1 -c -); then
    curl -fsSL --retry 2 --max-time 200 "$url" -o "$name.part"
    echo "$(curl -fsSL "$url.sha1")  $name.part" | shasum -a 1 -c -
    mv "$name.part" "$name"
  fi
) &
fetch=$!
"$gradle" --no-daemon --max-workers=2 getTestDeps >runtime.log 2>&1 || { tail -30 runtime.log; exit 1; }
mkdir -p lib
tr ':' '\n' < classpath | while read -r f || [[ -n "$f" ]]; do
 if [[ "$f" == *.aar ]]; then unzip -p "$f" classes.jar > "lib/$(basename "$f").jar"; else ln -sf "$f" lib/; fi
done
du -sh gradle-cache
wait "$fetch"
