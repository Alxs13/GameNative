# Command Center same-origin gateway

The Fetch-compatible `commercial/command-gateway.mjs` composes the private command API and fixed static UI routes at `/command/`. It does not start a network listener or configure any real identity provider. Only five named UI assets are served; no generic file server, directory listing, SQL, or backend source exposure. All static responses are non-cacheable and have a restrictive CSP. API requests still delegate to the existing authorization and rate-limit boundary. The public login shell contains no administrative data; its identity adapter remains disabled until verified.

Run `node --test commercial/*.test.mjs`. Before production, supply the real identity adapter and database-backed command dependencies, review identity-provider-specific CSP additions (never wildcards), HTTPS/reverse proxy limits, distributed rate limits, MFA and session revocation. Deployment and payment processing are not included.
