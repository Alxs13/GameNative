-- Review and apply ONLY to a dedicated Bee Games Supabase project,
-- after schema-review.sql and command-schema-review.sql.
-- No login/password is created here. Provision credentials privately.
begin;
create role bee_command nologin noinherit nobypassrls;
grant usage on schema bee_private, auth to bee_command;
grant select (id,user_id,not_after) on auth.sessions to bee_command;
grant select (status,paid_through) on bee_private.subscriptions to bee_command;
grant select (processed_at) on bee_private.payment_events to bee_command;
grant select (account_id,fingerprint,revoked_at) on bee_private.devices to bee_command;
grant update (revoked_at) on bee_private.devices to bee_command;
grant select (account_id,fingerprint), delete on bee_private.device_challenges to bee_command;
grant select (id,action,created_at,outcome), insert (actor_id,action,outcome) on bee_private.admin_audit to bee_command;
grant usage on sequence bee_private.admin_audit_id_seq to bee_command;
grant select, insert, update (hits) on bee_private.command_rate_limits to bee_command;
create policy command_subscriptions_read on bee_private.subscriptions for select to bee_command using (true);
create policy command_events_read on bee_private.payment_events for select to bee_command using (true);
create policy command_devices_read on bee_private.devices for select to bee_command using (true);
create policy command_devices_revoke on bee_private.devices for update to bee_command using (revoked_at is null) with check (revoked_at is not null);
create policy command_challenges_read on bee_private.device_challenges for select to bee_command using (true);
create policy command_challenges_delete on bee_private.device_challenges for delete to bee_command using (true);
create policy command_audit_read on bee_private.admin_audit for select to bee_command using (true);
create policy command_audit_insert on bee_private.admin_audit for insert to bee_command with check (action = 'revoke_device' and outcome in ('allowed','failed'));
create policy command_limits_read on bee_private.command_rate_limits for select to bee_command using (true);
create policy command_limits_insert on bee_private.command_rate_limits for insert to bee_command with check (hits = 1);
create policy command_limits_update on bee_private.command_rate_limits for update to bee_command using (true) with check (true);
commit;
-- Verify actual auth.sessions RLS and privileges for the dedicated role in staging.
-- If session visibility is denied, fail closed; do not grant broad auth access.
-- No membership for anon or authenticated; do not expose bee_private via Data API.
