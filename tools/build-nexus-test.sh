#!/usr/bin/env bash
# Build a universal, debug-signed test APK without upstream signing secrets.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
git submodule update --init --recursive iq80-leveldb/upstream snappy-java/upstream
mkdir -p "$HOME/.android" dist
# The upstream Secrets Gradle plugin requires a local.properties file.
# Preserve developer configuration; CI creates only non-secret defaults.
if [ ! -f local.properties ]; then
  sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [ -z "$sdk_root" ] || [ ! -d "$sdk_root" ]; then
    echo "Android SDK not found: set ANDROID_HOME or ANDROID_SDK_ROOT" >&2
    exit 1
  fi
  # Do not put empty service keys here: the Secrets plugin overrides
  # explicit BuildConfig fields with invalid bare Java expressions.
  printf 'sdk.dir=%s\n' "$sdk_root" > local.properties
fi
if [ ! -f "$HOME/.android/debug.keystore" ]; then
  keytool -genkeypair -keystore "$HOME/.android/debug.keystore" -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi
# Fail early if the generated Java config is invalid, before compiling Kotlin.
bash ./gradlew --no-daemon --stacktrace :app:generateModernDebugBuildConfig
config_file=app/build/generated/source/buildConfig/modern/debug/app/gamenative/BuildConfig.java
test -s "$config_file"
config_check_dir="$(mktemp -d)"
trap 'rm -rf "$config_check_dir"' EXIT
javac -proc:none -d "$config_check_dir" "$config_file"
bash ./gradlew --no-daemon --stacktrace :app:bundleModernDebug
java -Xmx3g -jar tools/bundletool-all-1.17.2.jar build-apks \
  --bundle=app/build/outputs/bundle/modernDebug/app-modern-debug.aab \
  --output=dist/nexus-test.apks --overwrite --mode=universal \
  --ks="$HOME/.android/debug.keystore" --ks-pass=pass:android \
  --ks-key-alias=androiddebugkey --key-pass=pass:android
unzip -p dist/nexus-test.apks universal.apk > dist/nexus-gaming-test.apk
test -s dist/nexus-gaming-test.apk
# Verify that the packaged APK really targets the modern SDK and ARM64.
sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
aapt="$sdk_root/build-tools/34.0.0/aapt"
if [ -x "$aapt" ]; then
  "$aapt" dump badging dist/nexus-gaming-test.apk > dist/nexus-apk-badging.txt
  grep -Fx "targetSdkVersion:'36'" dist/nexus-apk-badging.txt
  grep -E "^native-code:.*'arm64-v8a'" dist/nexus-apk-badging.txt
else
  echo "Android build-tools 34.0.0 required to verify target SDK and ABI" >&2
  exit 1
fi
sha256sum dist/nexus-gaming-test.apk > dist/nexus-gaming-test.apk.sha256
