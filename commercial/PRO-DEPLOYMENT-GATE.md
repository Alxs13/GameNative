# NEXUS Pro — reference integration, not deployed
- The existing signed lease service now has a reference HTTP boundary and parameterized SQL repository.
- Before mounting routes: provision a separate restricted lease DB role and verified provider-session check; use a durable shared rate limiter, database-backed device registration with user consent and maximum device count, expired-challenge cleanup, and revocation concurrency tests.
- The repository conditionally consumes a challenge in a single SQL statement; test against real PostgreSQL and test races with revocation. A previously issued offline lease is not immediately revocable.
- Configure an Ed25519 signing key privately and pin corresponding public key in the Android verifier; do not trust client-supplied keys, payment status, identities or clocks.
- Payment provider, authenticated canonical payment events, device enrollment and Android enforcement remain unimplemented in production.
- Do not mount these routes on the locked preview, charge users, or restrict existing local game access.
