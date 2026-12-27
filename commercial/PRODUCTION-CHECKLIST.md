# Command Center: activation gate
The live preview remains denied. `BEE_COMMAND_ENABLED=true` is not sufficient on its own: a production composition must be connected to the HTTP listener and browser identity adapter, official Supabase SDK and pg must be pinned with a committed lockfile, and the exact restricted database credentials must be provisioned.
- Provision only the dedicated bee_command role; never use postgres, service_role or a secret API key as a substitute.
- Obtain the actual Supabase direct/session-pooler connection details and trusted CA through the project dashboard. Confirm network compatibility. Store the URI and CA only in Render private environment.
- Run prepareProductionCommand; verify role and column grants, TLS verification, and session visibility with a real provider session; test owner and non-owner, AAL1, stale MFA, revoked sessions, malformed input and limit exhaustion.
- Bundle the official SDK locally and configure the browser login form; do not put private DB credentials, the owner UUID, or secret keys in browser config.
- Only after independent verification deploy the production listener and verify the owner's actual login. Keep registration and account security available separately. No administrative grants merely from email confirmation or TOTP enrollment.

## Observed activation blockers (2026-12-27)
- Render starts command-preview.mjs, not command-live.mjs; activation and private database configuration are absent. The connector cannot change the start command.
- Dedicated bee_command is NOLOGIN. Managed auth.sessions has RLS enabled and zero policies. The connected postgres session cannot SET ROLE bee_command. Do not bypass RLS or grant a privileged database role to the service. Obtain supported restricted session visibility and login provisioning from the project administrator/provider before changing the Render listener.
- Production listener logs only fixed activation failure categories or missing environment variable names; it never logs URI, certificate, exception text or credentials.
