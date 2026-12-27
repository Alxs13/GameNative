# NEXUS Gaming — experimental GameNative fork

NEXUS is an unofficial personal Android PC gaming experiment based on GameNative (GPL-3.0). See [upstream README](README.md), [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES). Original credits and bundled-component terms remain in force.

## First milestone
- Local execution only; no PC streaming.
- Retain the upstream engine, store login, downloads, input and runtime.
- Modern build variant: target SDK 36, ARM64, scoped storage. The legacy SDK 28 test APK triggered a Play Protect warning on the target Samsung; keep device protections enabled. Some legacy-only features may differ and need retesting.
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

## Isaac Afterbirth+ validation (Steam app 250900)
The Workshop dialog reuses GameNative's subscription query, selection, download and folder picker. It is not a new mod compatibility solver.
1. Confirm the Steam account owns Rebirth and Afterbirth+ (and required DLC); select the intended DLCs using the existing DLC manager.
2. Back up saves, then launch the unmodded game and confirm controls and local execution.
3. Open NEXUS Mod Manager, select one Afterbirth+-compatible Workshop subscription and apply. Check download completion and the in-game Mods menu.
4. If missing, inspect the Wine Documents/My Games/Binding of Isaac Afterbirth+ Mods directory; use the existing folder picker only after confirming the actual game path. Newer expansions may use different directories.
5. Add remaining mods incrementally; log crash, startup, save and frame-rate behavior. No guarantee of compatibility with mods requiring Repentance or external dependencies.
6. Verify persistence and offline startup where the game allows it. Test at native or reduced resolution, targeting 60 FPS but recording measured results only.
Reference: https://wofsauge.github.io/IsaacDocs/abp/tutorials/faq.html

## Persistent personal signing (Termux)
CI artifacts remain experimental and are signed with an ephemeral debug key. Do not install these directly over a personal persistent installation. On Android install the Termux packages `apksigner` and `openjdk-21`, download the artifact, and verify the supplied SHA-256 checksum first. Then use `bash tools/sign-nexus-local.sh input.apk output.apk` to sign with a permanent PKCS12 keystore created in the user's private Termux directory. Keep a secure separate backup of the keystore and password. Never upload these to GitHub, the chat, or a public folder. Verify the printed certificate fingerprint on each update; use the same key every time. Do not regenerate or overwrite the key.
The already installed build 5 used a different ephemeral certificate and cannot be updated with this new key. Export and verify saves, sync cloud saves when available, and preserve relevant mods before any removal. Local signing cannot recover the old key, migrate private Android application data, or guarantee compatibility. After this one-time migration, Android normally preserves application data when installing a compatible update signed with the same key and package ID. Do not uninstall the working app until the backup and migration plan have been verified.
