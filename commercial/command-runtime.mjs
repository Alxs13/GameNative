import { createAuthBoundary } from './auth-boundary.mjs';
import { createCommandCenter, createCommandRepository } from './command-center.mjs';
import { createCommandRateLimiter } from './command-rate-limit.mjs';
import { createCommandGateway } from './command-gateway.mjs';

const UUID = /^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/i;

// Session existence is checked on every administrative operation, with database time.
export function createSessionChecker(pool) {
  if (typeof pool?.query !== 'function') throw new Error('invalid_session_pool');
  return async ({ accountId, sessionId }) => {
    if (!UUID.test(accountId ?? '') || !UUID.test(sessionId ?? '')) return false;
    const { rows } = await pool.query(
      'select exists(select 1 from auth.sessions where id = $1 and user_id = $2 and (not_after is null or not_after > now())) as active',
      [sessionId, accountId]);
    return rows.length === 1 && rows[0].active === true;
  };
}

// Composition root. All inputs must come from trusted server configuration,
// never request parameters. Supply the official Supabase SDK createClient
// and a pg Pool connected as the restricted command role.
export function createCommandRuntime({ pool, createClient, supabaseUrl, publishableKey, ownerAccountId }) {
  if (typeof pool?.query !== 'function' || typeof pool?.connect !== 'function' ||
      typeof createClient !== 'function' || !UUID.test(ownerAccountId ?? '') ||
      typeof publishableKey !== 'string' || !/^sb_publishable_[A-Za-z0-9_-]+$/.test(publishableKey)) {
    throw new Error('invalid_runtime_config');
  }
  let url;
  try { url = new URL(supabaseUrl); } catch { throw new Error('invalid_runtime_config'); }
  if (url.protocol !== 'https:' || !/^[a-z0-9]+\.supabase\.co$/.test(url.hostname) ||
      url.username || url.password || url.port || url.pathname !== '/' || url.search || url.hash) {
    throw new Error('invalid_runtime_config');
  }
  const auth = createAuthBoundary({
    createAuthClient: () => createClient(url.origin, publishableKey, {
      auth: { persistSession: false, autoRefreshToken: false, detectSessionInUrl: false },
    }),
    isSessionActive: createSessionChecker(pool),
    ownerAccountId,
    issuer: url.origin + '/auth/v1',
  });
  return createCommandGateway({ identity:{projectUrl:url.origin,publishableKey}, command: createCommandCenter({
    auth, repository: createCommandRepository(pool), ownerAccountId,
    rateLimit: createCommandRateLimiter(pool),
  }) });
}
