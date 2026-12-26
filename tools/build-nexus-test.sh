#!/usr/bin/env bash
# Build a universal, debug-signed test APK without upstream signing secrets.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
git submodule update --init --recursive iq80-leveldb/upstream snappy-java/upstream
mkdir -p "$HOME/.android" dist
if [ ! -f "$HOME/.android/debug.keystore" ]; then
  keytool -genkeypair -keystore "$HOME/.android/debug.keystore" -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi
bash ./gradlew --no-daemon :app:bundleLegacyDebug
java -Xmx3g -jar tools/bundletool-all-1.17.2.jar build-apks \
  --bundle=app/build/outputs/bundle/legacyDebug/app-legacy-debug.aab \
  --output=dist/nexus-test.apks --overwrite --mode=universal \
  --ks="$HOME/.android/debug.keystore" --ks-pass=pass:android \
  --ks-key-alias=androiddebugkey --key-pass=pass:android
unzip -p dist/nexus-test.apks universal.apk > dist/nexus-gaming-test.apk
test -s dist/nexus-gaming-test.apk
sha256sum dist/nexus-gaming-test.apk > dist/nexus-gaming-test.apk.sha256
