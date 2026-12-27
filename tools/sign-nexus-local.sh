#!/usr/bin/env bash
# Sign an existing, verified NEXUS APK locally. Never upload the private key.
set -euo pipefail
umask 077
if [ "$#" -ne 2 ]; then
  echo "Usage: bash sign-nexus-local.sh input.apk output.apk" >&2
  exit 2
fi
input="$1"
output="$2"
if [ ! -f "$input" ] || [ "$input" = "$output" ] || [ -e "$output" ]; then
  echo "Provide an existing input and a new, distinct output path." >&2
  exit 2
fi
for tool in apksigner keytool; do
  command -v "$tool" >/dev/null || { echo "Missing $tool" >&2; exit 1; }
done
apksigner verify "$input"
keydir="$HOME/.nexus-signing"
key="$keydir/nexus.p12"
mkdir -p "$keydir"
chmod 700 "$keydir"
if [ ! -f "$key" ]; then
  echo "Creating permanent NEXUS signing key. Choose and securely keep a strong password."
  keytool -genkeypair -keystore "$key" -storetype PKCS12 -alias nexus -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=NEXUS Gaming"
  chmod 600 "$key"
fi
tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT
apksigner sign --ks "$key" --ks-key-alias nexus --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$tmpdir/nexus.apk" "$input"
apksigner verify --verbose --print-certs "$tmpdir/nexus.apk"
mv "$tmpdir/nexus.apk" "$output"
echo "Signed APK: $output"
echo "Keep an encrypted backup of $key and its password. Never share either."
