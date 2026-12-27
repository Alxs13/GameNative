import { canAdminister } from './owner-access.mjs';

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const FINGERPRINT = /^[a-f0-9]{64}$/;
const safeCount = v => {
  const n = Number(v);
  if (!Number.isSafeInteger(n) || n < 0) throw new Error('invalid_database_count');
  return n;
};

// Only a dedicated least-privilege backend database role may use this adapter.
// All parameters are bound. Never expose pool credentials to Android.
export function createCommandRepository(pool) {
  return Object.freeze({
    async summary() {
      const { rows } = await pool.query(`
        select
          (select count(*) from bee_private.subscriptions where status in ('active','cancelled_at_period_end') and paid_through > now()) as paid,
          (select count(*) from bee_private.subscriptions where status = 'past_due') as past_due,
          (select count(*) from bee_private.devices where revoked_at is null) as active_devices,
          (select count(*) from bee_private.payment_events where processed_at is null) as unprocessed_events
      `);
      const row = rows[0];
      return { paidSubscriptions: safeCount(row.paid), pastDueSubscriptions: safeCount(row.past_due),
        activeDevices: safeCount(row.active_devices), pendingPaymentEvents: safeCount(row.unprocessed_events) };
    },
    async audit(limit) {
      const { rows } = await pool.query(
        'select action, created_at, outcome from bee_private.admin_audit order by id desc limit $1', [limit]);
      return rows.map(row => ({ action: row.action, createdAt: row.created_at, outcome: row.outcome }));
    },
    async revokeDevice({ actorId, accountId, fingerprint }) {
      const db = await pool.connect();
      try {
        await db.query('begin');
        const result = await db.query(
          'update bee_private.devices set revoked_at = now() where account_id = $1 and fingerprint = $2 and revoked_at is null returning account_id',
          [accountId, fingerprint]);
        await db.query('delete from bee_private.device_challenges where account_id = $1 and fingerprint = $2', [accountId, fingerprint]);
        await db.query("insert into bee_private.admin_audit(actor_id,action,outcome) values ($1,'revoke_device',$2)",
          [actorId, result.rowCount === 1 ? 'allowed' : 'failed']);
        await db.query('commit');
        return result.rowCount === 1;
      } catch (error) {
        await db.query('rollback').catch(() => {});
        throw error;
      } finally { db.release(); }
    },
  });
}

export function createCommandCenter({ auth, repository, ownerAccountId, rateLimit, clock = () => Math.floor(Date.now()/1000) }) {
  if (!auth || !repository || !UUID.test(ownerAccountId ?? '') || typeof rateLimit !== 'function') throw new Error('invalid_admin_config');
  async function authorize(authorization, action) {
    const identity = await auth.authenticate(authorization, { admin: true });
    if (!canAdminister(identity, ownerAccountId, clock())) throw new Error('admin_forbidden');
    // Inject a persistent server-side limiter keyed by authenticated account and operation.
    if (await rateLimit(identity.accountId, action) !== true) throw new Error('rate_limited');
    return identity;
  }
  return Object.freeze({
    async summary(authorization) {
      await authorize(authorization, 'summary');
      return repository.summary();
    },
    async audit(authorization, limit = 20) {
      await authorize(authorization, 'audit');
      if (!Number.isSafeInteger(limit) || limit < 1 || limit > 100) throw new Error('invalid_limit');
      return repository.audit(limit);
    },
    async revokeDevice(authorization, body) {
      const actor = await authorize(authorization, 'revoke_device');
      if (!body || !UUID.test(body.accountId ?? '') || !FINGERPRINT.test(body.fingerprint ?? '')) throw new Error('invalid_device');
      return { revoked: await repository.revokeDevice({ actorId: actor.accountId, accountId: body.accountId, fingerprint: body.fingerprint }) };
    },
  });
}
