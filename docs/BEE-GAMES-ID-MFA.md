# Bee Games ID — owner MFA integration

The dedicated Supabase project has been provisioned with the private Command Center schema, six RLS-protected tables and restricted role. The browser identity adapter uses an injected official Supabase SDK, password authentication, verified email, a previously enrolled TOTP factor, AAL2 and a maximum local authorization window of five minutes. It does not automatically enroll a factor after password-only authentication, persist tokens, expose an admin credential or grant admin access. Every API request independently enforces the configured owner UUID and current session.

The existing default identity-provider.mjs stays locked; wire the adapter into a locally bundled SDK with trusted on-page credential and TOTP dialogs, exact project origin CSP, and verified owner enrollment outside the public login. Do not add credentials to source or ask for a password/TOTP in chat. Use only the publishable key in browser configuration. Provision the database login and secret in the server environment; no public deployment yet. Verify actual owner sign-in and sign-out, recovery process, role restrictions, and session revocation end to end before enabling the production interface.

Tests: node --test commercial/*.test.mjs. Tests use a mock SDK, not a live owner session.
