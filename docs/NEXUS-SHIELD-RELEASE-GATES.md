# NEXUS Shield — release gates
The auth-boundary reference adapter requires provider-verified tokens, a current user record, server-side session revocation, and recent TOTP MFA for administration. It accepts only the configured immutable owner ID. No owner email, RUT, or password belongs in the repository, APK, telemetry or build logs. The owner must register privately, verify email, enroll MFA, and have the verified account ID provisioned from the protected server configuration. No live identity service is connected by this change; test doubles are not production integration tests.

Before commercial build:
- Dedicated identity project, signup verification, password reset, brute-force and credential stuffing protection, short session lifetime, MFA recovery, revocation, protected owner provisioning.
- Private data schema, least privilege and RLS where exposed. Verified provider tokens and session checks on every sensitive API; no privilege decisions from client metadata. Rate-limit and audit admin endpoints. Device key proof-of-possession before signed entitlement issuance.
- Android Credential Manager, Android Keystore for device keys, secure storage review, TLS, signed production APK and appropriate integrity attestation. Never share store tokens with the commercial backend.
- Archive extraction and native-runtime audit, per-game path boundaries, no upload of mod binaries or saves without explicit consent. Treat native mods as untrusted code. Existing runtime is not a complete security sandbox.
- External security review, dependency scanning, signed update verification, privacy policy and commercial licensing clearance. No production release until actual integration and regression tests pass.

Product roadmap: Intelligence uses observed hardware/benchmark data; Community shares opt-in configuration metadata only; Performance Lab reports measured metrics; Vault uses explicit opt-in exports and encrypted storage; Shield enforces real security controls. These are not represented as completed features.
