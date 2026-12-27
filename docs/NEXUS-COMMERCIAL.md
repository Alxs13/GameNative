# NEXUS Gaming — commercial readiness

Product owner and intended sole application administrator: Alexis Olivares Olivares.
This attribution is not an authentication credential or an ownership claim over upstream code.

## Security architecture (not deployed)
- Player identity and store accounts are distinct from NEXUS administrative identity.
- Bind the sole administrator to a verified immutable identity ID on a dedicated backend, established out of band. Do not grant access based on display name, email alone, device ID, client flags or locally stored roles.
- Require MFA and fresh authentication for sensitive operations. Enforce authorization at every backend endpoint; deny by default, validate resource ownership, throttle requests, audit changes and revoke sessions.
- Keep admin credentials and signing keys out of APKs and source control. No Steam tokens in telemetry or administrative dashboards.
- Publish a dedicated privacy policy, retention/deletion procedures and incident contact before accepting users.
- Use Android Keystore for supported device secrets; review token storage, exported components, intent inputs, ZIP/import path traversal, native boundaries and WebViews. Enforce TLS for external endpoints after validating compatibility with loopback/runtime services. Never disable Play Protect or pretend client obfuscation is an authorization mechanism.
- Production release must be non-debuggable, signed by a permanent protected key and verified. Pin CI dependencies by immutable revision and audit dependencies and bundled native libraries. The present GitHub test workflow is not a commercial release workflow.
- No claim of being unhackable; conduct threat modelling, regression tests, dependency review and independent security testing.

## Distribution blockers
The GPL-3.0 Kotlin/Java application can be sold in accordance with the license, including corresponding source and recipients' redistribution rights. See LICENSE and THIRD_PARTY_NOTICES.
The current build also contains separately licensed proprietary shims/helpers. Do not distribute or sell them without a verified grant. Inventory assets and native libraries, obtain permission or replace them with independently licensed implementations, and test functionality after removal. Do not defeat their package checks. Audit Steam/other store terms, branding, trademark, SDK and game distribution rights. Do not bundle games or imply Valve endorsement.
Keep current app ID during personal testing. A commercial app ID and app signing migration require testing and explicit planning.
Suggested commercial model: paid installation, support or optional independent online services; no restriction of GPL rights.
Current status: internal prototype; no admin service, billing, legal clearance or production release is active.
