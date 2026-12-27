"""Generate an informational manifest for a CI debug beta, never a signed update feed."""
import hashlib
import json
import os
import re
from pathlib import Path

def build_manifest(apk, badging, signature, commit, run_id):
    if not re.fullmatch(r"[0-9a-f]{40}", commit) or not re.fullmatch(r"[0-9]+", run_id):
        raise ValueError("Invalid CI provenance")
    package = re.search(r"^package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']+)'", badging, re.M)
    certs = re.findall(r"^Signer #[0-9]+ certificate SHA-256 digest: ([a-fA-F0-9]{64})$", signature, re.M)
    if not package or package.group(1) != "app.gamenative" or len(certs) != 1:
        raise ValueError("Unexpected package or signer count")
    if not re.search(r"^targetSdkVersion:'36'$", badging, re.M) or not re.search(r"^native-code:.*'arm64-v8a'", badging, re.M):
        raise ValueError("Unexpected target SDK or ABI")
    if not re.search(r"^Verified using v[23] scheme .*: true$", signature, re.M):
        raise ValueError("APK lacks verified modern signature")
    if not apk.is_file() or apk.stat().st_size == 0:
        raise ValueError("Empty artifact")
    with apk.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    return {
        "schema": 1, "channel": "debug-beta", "production": False,
        "automaticUpdateAllowed": False, "package": package.group(1),
        "versionCode": int(package.group(2)), "versionName": package.group(3),
        "targetSdk": 36, "requiredAbi": "arm64-v8a",
        "sourceCommit": commit, "workflowRun": run_id,
        "apk": apk.name, "sizeBytes": apk.stat().st_size, "sha256": digest,
        "signerCertificateSha256": certs[0].lower(),
        "warning": "CI debug signer may change. Do not uninstall an existing app to resolve a signature conflict; preserve local data. Not a signed update manifest."
    }

def main():
    dist = Path("dist")
    result = build_manifest(dist / "nexus-gaming-test.apk",
        (dist / "nexus-apk-badging.txt").read_text(),
        (dist / "nexus-apk-signature.txt").read_text(),
        os.environ["GITHUB_SHA"], os.environ["GITHUB_RUN_ID"])
    (dist / "nexus-release-manifest.json").write_text(json.dumps(result, indent=2) + "\n")

if __name__ == "__main__":
    main()
