"""Test the gate with fake Android CLI tools; never use a real private key."""
import hashlib
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

SCRIPT = Path(__file__).with_name("sign-nexus-local.sh").resolve()
CERT = "a" * 64
class SigningGateTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.home = self.root / "home"
        self.key = self.home / ".nexus-signing" / "nexus.p12"
        self.key.parent.mkdir(parents=True)
        self.key.write_bytes(b"test-only-placeholder")
        self.bin = self.root / "bin"
        self.bin.mkdir()
        self.input = self.root / "input.apk"
        self.input.write_bytes(b"fake beta")
        self.output = self.root / "output.apk"
        self.hash = hashlib.sha256(self.input.read_bytes()).hexdigest()
        self.env = dict(os.environ, HOME=str(self.home), PATH=str(self.bin)+os.pathsep+os.environ["PATH"])
        self.fake("aapt", """#!/bin/sh
printf "%s\\n" "package: name='app.gamenative' versionCode='30' versionName='beta'" "targetSdkVersion:'36'" "native-code: 'arm64-v8a'" "application-debuggable"
""")
        self.fake("apksigner", """#!/bin/bash
set -eu
if [ "$1" = sign ]; then
  while [ "$1" != --out ]; do shift; done
  cp "$3" "$2"
else
  echo 'Verified using v2 scheme (APK Signature Scheme v2): true'
  echo "Signer #1 certificate SHA-256 digest: """ + CERT + """"
fi
""")
    def tearDown(self):
        self.tmp.cleanup()
    def fake(self, name, body):
        path = self.bin / name
        path.write_text(body)
        path.chmod(0o700)
    def sign(self, digest=None, cert=CERT):
        return subprocess.run(["bash", str(SCRIPT), str(self.input), str(self.output), digest or self.hash, cert], env=self.env, capture_output=True, text=True)
    def test_expected_input_and_signer(self):
        result = self.sign()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue(self.output.is_file())
    def test_wrong_hash_or_signer_rejected(self):
        self.assertNotEqual(self.sign("b"*64).returncode, 0)
        self.assertFalse(self.output.exists())
        self.assertNotEqual(self.sign(cert="b"*64).returncode, 0)
        self.assertFalse(self.output.exists())
    def test_no_implicit_key_generation_or_overwrite(self):
        self.key.unlink()
        self.assertNotEqual(self.sign().returncode, 0)
        self.assertFalse(self.key.exists())
        self.output.write_bytes(b"keep")
        self.assertNotEqual(self.sign().returncode, 0)
        self.assertEqual(self.output.read_bytes(), b"keep")
if __name__ == "__main__":
    unittest.main()
