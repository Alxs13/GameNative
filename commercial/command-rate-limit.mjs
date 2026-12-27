// Shared PostgreSQL limiter; unlike an in-process Map, this works across server instances.
// Uses DB clock and one atomic statement. A failure throws and the command is denied.
const limits = Object.freeze({ summary: 30, audit: 20, revoke_device: 5 });
export function createCommandRateLimiter(pool) {
  if (typeof pool?.query !== 'function') throw new Error('invalid_rate_limit_config');
  return async function check(accountId, action) {
    if (!Object.hasOwn(limits, action)) return false;
    const { rows } = await pool.query(`
      insert into bee_private.command_rate_limits (account_id, action, minute_bucket, hits)
      values ($1, $2, date_trunc('minute', statement_timestamp()), 1)
      on conflict (account_id, action, minute_bucket)
      do update set hits = bee_private.command_rate_limits.hits + 1
      where bee_private.command_rate_limits.hits < $3
      returning hits
    `, [accountId, action, limits[action]]);
    return rows.length === 1;
  };
}
