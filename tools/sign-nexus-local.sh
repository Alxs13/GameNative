#!/usr/bin/env bash
# Sign a verified beta locally. Never create, upload or disclose a private key here.
set -euo pipefail
umask 077
export LC_ALL=C
if [ "$#" -ne 4 ]; then
  echo "Usage: bash tools/sign-nexus-local.sh input.apk output.apk trusted-input-sha256 pinned-signer-sha256" >&2
  exit 2
fi
input="$1"; output="$2"; expected_hash="$3"; expected_cert="$4"
if [[ ! "$expected_hash" =~ ^[0-9a-f]{64}$ || ! "$expected_cert" =~ ^[0-9a-f]{64}$ ]]; then
  echo "Expected hashes must be lowercase SHA-256 hex." >&2
  exit 2
fi
if [ ! -f "$input" ] || [ -e "$output" ] || [ -L "$output" ] || [ "$input" = "$output" ]; then
  echo "Provide an existing input and a new, distinct output path." >&2
  exit 2
fi
for tool in apksigner aapt sha256sum; do
  command -v "$tool" >/dev/null || { echo "Missing $tool" >&2; exit 1; }
done
key="$HOME/.nexus-signing/nexus.p12"
if [ ! -f "$key" ] || [ -L "$key" ]; then
  echo "Signing key missing. Provision it explicitly and pin its public certificate fingerprint first." >&2
  exit 1
fi
tmpdir="$(mktemp -d "$(dirname -- "$output")/.nexus-sign.XXXXXX")"
trap 'rm -rf -- "$tmpdir"' EXIT
# Stage a private copy and validate the exact bytes that will be signed.
cp -- "$input" "$tmpdir/input.apk"
actual_hash="$(sha256sum "$tmpdir/input.apk" | cut -d ' ' -f 1)"
[ "$actual_hash" = "$expected_hash" ] || { echo "Input SHA-256 mismatch" >&2; exit 1; }
apksigner verify "$tmpdir/input.apk"
aapt dump badging "$tmpdir/input.apk" > "$tmpdir/input.badging"
grep -q "^package: name='app.gamenative' " "$tmpdir/input.badging"
grep -Fxq "targetSdkVersion:'36'" "$tmpdir/input.badging"
grep -Eq "^native-code:.*'arm64-v8a'" "$tmpdir/input.badging"
grep -Fxq "application-debuggable" "$tmpdir/input.badging"
# Keep the password in the local apksigner prompt, not process args or CI.
apksigner sign --ks "$key" --ks-key-alias nexus --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$tmpdir/nexus.apk" "$tmpdir/input.apk"
apksigner verify --verbose --print-certs "$tmpdir/nexus.apk" > "$tmpdir/signature"
actual_cert="$(sed -n 's/^Signer #[0-9][0-9]* certificate SHA-256 digest: //p' "$tmpdir/signature" | tr 'A-F' 'a-f')"
[ "$actual_cert" = "$expected_cert" ] || { echo "Output certificate mismatch" >&2; exit 1; }
grep -Eq '^Verified using v[23] scheme .*: true$' "$tmpdir/signature"
aapt dump badging "$tmpdir/nexus.apk" > "$tmpdir/output.badging"
cmp -s "$tmpdir/input.badging" "$tmpdir/output.badging" || { echo "Package metadata changed" >&2; exit 1; }
# Same-filesystem hard link atomically publishes only if the destination is absent.
ln -- "$tmpdir/nexus.apk" "$output"
sha256sum "$output"
echo "Locally signed DEBUG beta: $output"
echo "Not a production release. Keep an encrypted offline backup of your key."
