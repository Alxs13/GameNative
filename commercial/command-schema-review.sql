-- DRAFT ONLY, after schema-review.sql. Not applied to a live database.
begin;
create table bee_private.command_rate_limits (
  account_id uuid not null references auth.users(id) on delete cascade,
  action text not null check(action in ('summary','audit','revoke_device')),
  minute_bucket timestamptz not null,
  hits integer not null check(hits between 1 and 30),
  primary key(account_id, action, minute_bucket)
);
create index command_rate_limits_expiry on bee_private.command_rate_limits(minute_bucket);
alter table bee_private.command_rate_limits enable row level security;
revoke all on bee_private.command_rate_limits from public, anon, authenticated;
commit;
-- Provision a dedicated backend role with minimum required permissions and reviewed RLS
-- policies. Schedule deletion of old buckets separately. No database grants are applied here.
