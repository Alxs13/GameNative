import importlib.util
import tempfile
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("manifest", Path(__file__).with_name("nexus-release-manifest.py"))
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)

class ManifestTest(unittest.TestCase):
    def test_debug_manifest_and_rejection(self):
        with tempfile.TemporaryDirectory() as folder:
            apk = Path(folder) / "beta.apk"
            apk.write_bytes(b"example")
            badging = "package: name='app.gamenative' versionCode='30' versionName='beta'\ntargetSdkVersion:'36'\nnative-code: 'arm64-v8a'\n"
            signature = "Verified using v2 scheme (APK Signature Scheme v2): true\nSigner #1 certificate SHA-256 digest: " + "a" * 64 + "\n"
            result = module.build_manifest(apk, badging, signature, "b" * 40, "123")
            self.assertFalse(result["automaticUpdateAllowed"])
            self.assertFalse(result["production"])
            self.assertEqual(result["sizeBytes"], 7)
            for b, s in [(badging.replace("app.gamenative", "other.app"), signature),
                         (badging, signature.replace(": true", ": false")),
                         (badging, signature + "Signer #2 certificate SHA-256 digest: " + "c" * 64 + "\n")]:
                with self.assertRaises(ValueError):
                    module.build_manifest(apk, b, s, "b" * 40, "123")

if __name__ == "__main__":
    unittest.main()
