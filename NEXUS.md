# NEXUS Gaming — experimental GameNative fork

NEXUS is an unofficial personal Android PC gaming experiment based on GameNative (GPL-3.0). See [upstream README](README.md), [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES). Original credits and bundled-component terms remain in force.

## First milestone
- Local execution only; no PC streaming.
- Retain the upstream engine, store login, downloads, input and runtime.
- Legacy build variant (standard upstream sideload variant; not a requirement for older phones).
- Initial launcher branding in English and Spanish.

## Test build
Use Java 17, Android SDK 36, NDK 27.3.13750724 and CMake 3.22.1. From the repository root:
```bash
bash tools/build-nexus-test.sh
```
Output: `dist/nexus-gaming-test.apk` and SHA-256 checksum. The debug signing key is for testing only; separate machines may generate different keys. Never use upstream private keys or enter credentials into CI. APK retains the upstream application ID; it cannot coexist with the official installation, and signature conflicts must not be resolved by uninstalling without backing up saves and files. Do not treat this as a production release.

## Verification gate
First build, verify APK signature and checksum, then install on a test device and test startup, legitimate Steam login, download of an owned lightweight game, controls, local rendering, thermal behavior and save integrity. No compatibility or FPS claims until measured. Review upstream network services and analytics before entering account credentials. No paid feature bypass or DRM circumvention.

## Planned work
- Isolated application identity after auditing package-dependent integrations.
- Own UI and icons, independent performance profiles, thermal monitoring and controller configuration.
- Regression tests and documented compatibility matrix.
