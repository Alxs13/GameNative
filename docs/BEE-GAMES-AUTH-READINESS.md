# Preview identity-provider readiness
Render's locked preview exposes /readyz, a bounded cached check of the configured Supabase Auth settings endpoint. It verifies reachability and email provider availability using the publishable key only. No provider response, keys, user information or database contents are returned. /healthz remains independent for process health. Administrative API access stays locked.

Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY in Render. No service-role key, database password or owner UUID is needed for the preview. Before real administration, enroll the verified owner in a controlled login flow, require TOTP, provision the restricted backend database login privately, and run live authorization tests.
