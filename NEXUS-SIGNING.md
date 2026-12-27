# Local beta signing — explicit owner procedure

Do not generate signing keys in GitHub Actions, in chats, or on a shared server. On a trusted personal computer, independently provision the PKCS12 key at ~/.nexus-signing/nexus.p12 (alias nexus), using a strong passphrase. Store an encrypted backup offline. Obtain and record the public certificate SHA-256 from keytool -list -v. Never send the keystore or password.

Only use a successful GitHub artifact from the expected source commit and run. Obtain its trusted SHA-256 from that verified source; an unsigned manifest supplied alongside an untrusted APK is not authentication.

Run bash tools/sign-nexus-local.sh input.apk output.apk TRUSTED_INPUT_SHA256 PINNED_CERT_SHA256 locally with Android build-tools (aapt and apksigner) in PATH. Both digests must be lowercase hexadecimal. The script does not create keys or overwrite files. It checks the staged input, package, target SDK, ABI, debug flag, verified signature and the resulting pinned signer. It prints the new output hash.

This is still a debug APK. A different certificate generally cannot update an existing installation. Do not uninstall to resolve this; plan a data migration first. Commercial distribution requires a reviewed release build, permanent package/signature strategy, and redistribution rights. No automatic distribution or production signing has been enabled.
