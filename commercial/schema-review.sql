-- DESIGN DRAFT. Not a migration or a deployed database. Review against a dedicated Bee Games project.
-- No access from anonymous/authenticated clients. Backend DB role must be provisioned separately.
begin;
create schema if not exists bee_private;
revoke all on schema bee_private from public, anon, authenticated;
create table bee_private.subscriptions (
  account_id uuid primary key references auth.users(id) on delete cascade,
  provider text not null check (provider in ('google_play','mercado_pago','paddle')),
  provider_subscription_id text not null,
  plan_id text not null check (plan_id = 'nexus-pro-monthly'),
  status text not null check (status in ('active','cancelled_at_period_end','past_due','expired','revoked')),
  paid_through timestamptz not null,
  updated_at timestamptz not null default now(),
  unique(provider, provider_subscription_id)
);
create table bee_private.payment_events (
  provider text not null,
  event_id text not null,
  received_at timestamptz not null default now(),
  processed_at timestamptz,
  primary key(provider,event_id)
);
create table bee_private.devices (
  account_id uuid not null references auth.users(id) on delete cascade,
  fingerprint text not null check (fingerprint ~ '^[a-f0-9]{64}$'),
  public_spki text not null check (length(public_spki) <= 512),
  revoked_at timestamptz,
  created_at timestamptz not null default now(),
  primary key(account_id,fingerprint)
);
create table bee_private.device_challenges (
  id uuid primary key,
  account_id uuid not null,
  fingerprint text not null,
  nonce text not null unique check (length(nonce) = 43),
  expires_at timestamptz not null,
  foreign key(account_id,fingerprint) references bee_private.devices(account_id,fingerprint) on delete cascade
);
create index bee_device_challenge_expiry on bee_private.device_challenges(expires_at);
create table bee_private.admin_audit (
  id bigint generated always as identity primary key,
  actor_id uuid references auth.users(id) on delete set null,
  action text not null,
  created_at timestamptz not null default now(),
  outcome text not null check (outcome in ('allowed','denied','failed'))
);
alter table bee_private.subscriptions enable row level security;
alter table bee_private.payment_events enable row level security;
alter table bee_private.devices enable row level security;
alter table bee_private.device_challenges enable row level security;
alter table bee_private.admin_audit enable row level security;
revoke all on all tables in schema bee_private from public, anon, authenticated;
revoke all on all sequences in schema bee_private from public, anon, authenticated;
commit;
-- No direct API grants or client policies intentionally. A restricted backend role,
-- atomic challenge consumption, session verification, retention, webhook validation,
-- and access tests are required before deployment. No password/card/token fields.
