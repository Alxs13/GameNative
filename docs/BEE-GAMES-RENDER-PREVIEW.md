# Render locked preview

A real Node HTTP listener is available without external dependencies. It uses the fixed-origin gateway, bounded request bodies and headers, explicit methods, response-header allowlist and an HTTP health endpoint.

Preview build: node --test commercial/*.test.mjs
Preview start: node commercial/command-preview.mjs
Health check: /healthz
UI: /command/

The preview never connects to the Supabase database and denies every API identity, including syntactically valid tokens. No registration, subscriptions or administrator functionality is enabled. It is safe to expose the static shell only; it is not the production runtime. The production command runtime needs pinned dependencies (official Supabase SDK, PostgreSQL driver), a reviewed lockfile, private DB login, immutable owner UUID, and integrated browser MFA. Do not deploy it with privileged database credentials or enable an untested paywall.
