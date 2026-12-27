# Command Center: activation gate
The live preview remains denied. `BEE_COMMAND_ENABLED=true` is not sufficient on its own: a production composition must be connected to the HTTP listener and browser identity adapter, official Supabase SDK and pg must be pinned with a committed lockfile, and the exact restricted database credentials must be provisioned.
- Provision only the dedicated bee_command role; never use postgres, service_role or a secret API key as a substitute.
- Obtain the actual Supabase direct/session-pooler connection details and trusted CA through the project dashboard. Confirm network compatibility. Store the URI and CA only in Render private environment.
- Run prepareProductionCommand; verify role and column grants, TLS verification, and session visibility with a real provider session; test owner and non-owner, AAL1, stale MFA, revoked sessions, malformed input and limit exhaustion.
- Bundle the official SDK locally and configure the browser login form; do not put private DB credentials, the owner UUID, or secret keys in browser config.
- Only after independent verification deploy the production listener and verify the owner's actual login. Keep registration and account security available separately. No administrative grants merely from email confirmation or TOTP enrollment.
