# NEXUS 1.0 — release gates
Status: development branch, not a commercial release.
## P0: regression and compilation
- Compile Modern Debug; run targeted JVM and commercial server policy tests.
- Compare the new build with known working Build 5/6. Preserve existing app configuration, game files, controls, Steam login, cloud conflicts and export paths. Test signature migration before uninstalling; save data outside app storage first.
- Test installed games offline and legitimate multiplayer (including R.E.P.O. ticket/server diagnosis); do not imply compatibility before actual gameplay.
- Test Workshop partial download, enable/disable, path traversal, version updates and offline reactivation across distinct loaders; review archive extraction and native mod execution risks. Test manual mods and separate DLC versions.
- Test all input presets, layout cancel/save, touch sizes, sensitivity, haptics, rotation, gamepad focus and DeX. Test thermal guard without overriding Android safety.
## P1: existing capabilities
- Use existing library history/favorites, cloud save backup, optimize/rollback, performance HUD, Nexus Mods import and crash diagnostics. New hub exposes recent/favorites and live local device health.
- Add safe-mode/rollback controls only with reversible game-specific implementations. A generic mod directory cannot guarantee in-game load. Cloud vault/community require a separate service.
- Console shortcuts are external official services; native streaming and account linking are not implemented.
## P0: security and commercial deployment
- Separate Bee Games identity and billing from store identity. Provision verified owner UUID in backend, MFA, secure session checks, rate limits, RLS, device proof and signed lease verification. No hardcoded personal info.
- No charges until payment sandbox, webhook idempotency, cancellation/refund, and renewal tests pass. Official client launch gate must cover deep links and all launch entrypoints; GPL modifications can remove local checks.
- Audit upstream telemetry, crash reports, third-party ads, payment prompts and service dependencies; analytics default is now off for new installs, not proof that all telemetry is disabled. Log redaction is best effort only. Existing stored logs and opted-in users are unchanged.
- Permanent release signing, secure update verification, dependency inventory, threat model, independent penetration tests and privacy review.
- License/permission clearance for proprietary components and stores; source distribution and notices; Chile business, tax, customer support and consumer terms.
No paid production publication before all required gates pass. Record real test evidence, not inferred feature completion.
