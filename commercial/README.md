# Bee Games / NEXUS Pro — subscription foundation

Status: reference server-side entitlement logic only. No live checkout, payment provider, account database, API deployment, Android verification or enforced paywall exists yet. The installed prototype remains usable.

Product: NEXUS Gaming by Bee Games. Proposed paid service: NEXUS Pro, USD 10/month. Product owner and intended sole verified administrator: Alexis Olivares Olivares.

## Customer experience
- Preserve all existing working library, store, controller, mod and runtime settings.
- Normal commercial user: create/verify Bee Games account, subscribe, validate subscription before issuing a signed authorization for the official paid service.
- A valid authorization may be cached for offline use for at most 7 days and never beyond the paid-through timestamp. Actual games must independently support offline operation.
- Expired authorization: show renewal/reconnect screen. Do not delete or hold hostage files, local saves, purchased games or other store credentials. Keep export, account deletion, cancellation, and support available. Do not kill an ongoing game mid-save.
- Cancel at period end: retain paid access until expiration. Refund/revocation prevents renewal of the lease; existing offline authorizations cannot be revoked instantly while disconnected. Display clear terms.
- Owner access: provision a server-side complimentary entitlement for the verified owner, not a client name or hardcoded password. Admin access requires separate server-side authorization and MFA.

## Deployment requirements
- Obtain redistribution rights for proprietary upstream binaries or replace them; provide corresponding GPL source and preserve redistribution/modification rights. A modified GPL client can remove local checks. Independent online service entitlements are enforced server-side, never claim unbreakable DRM.
- Choose a permitted payment provider and verify seller account; Google Play distribution uses Play billing where required. No provider account or checkout was created.
- Store provider subscription IDs, verified account ID, paid-through date, revocation and event IDs server-side. Validate signed webhooks, fetch canonical provider status, handle idempotency and out-of-order events. Never accept paid status from a client or redirect page.
- Separate owner identity, player account, store credentials, and device keys. Provision server keys in a secret manager. Use HTTPS, rate limits, least privilege, audit logs, and key rotation.
- Issue leases only after account authentication and proof of possession of a registered device key; Android should verify the signature with the pinned public key, bind to the device key and use secure time/rollback detection. Integrate checks into every launch route of the official commercial build; never bypass Steam ownership checks.
- This module is not a web server and does not verify payment events or enforce admin privileges. Use the reference verifier and tests to validate the proposed lease policy before integrating.

Run unit tests with Node.js: `node --test commercial/entitlements.test.mjs`.
