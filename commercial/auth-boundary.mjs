import { canAdminister, issueOwnerLease } from './owner-access.mjs';

// Server-only adapter. Construct an isolated trusted Supabase Auth client per request.
// Never pass an auth client, owner ID, role, time, or session checker supplied by a caller.
export function createAuthBoundary({ createAuthClient, isSessionActive, ownerAccountId, issuer, audience = 'authenticated' }) {
  if (typeof createAuthClient !== 'function' || typeof isSessionActive !== 'function' ||
      typeof ownerAccountId !== 'string' || !ownerAccountId || typeof issuer !== 'string' || !issuer.startsWith('https://')) {
    throw new Error('invalid_server_auth_configuration');
  }
  async function authenticate(authorization, { admin = false } = {}) {
    if (typeof authorization !== 'string' || authorization.length > 16384) throw new Error('unauthorized');
    const match = /^Bearer ([A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+)$/.exec(authorization);
    if (!match) throw new Error('unauthorized');
    const token = match[1];
    const client = createAuthClient();
    const claimsResult = await client.auth.getClaims(token);
    const claims = claimsResult.data?.claims;
    const now = Math.floor(Date.now() / 1000);
    if (claimsResult.error || !claims || claims.iss !== issuer ||
        !(claims.aud === audience || (Array.isArray(claims.aud) && claims.aud.includes(audience))) ||
        typeof claims.sub !== 'string' || typeof claims.session_id !== 'string' ||
        !Number.isSafeInteger(claims.exp) || claims.exp <= now ||
        claims.is_anonymous === true) throw new Error('unauthorized');
    const userResult = await client.auth.getUser(token);
    const user = userResult.data?.user;
    if (userResult.error || !user || user.id !== claims.sub ||
        user.is_anonymous === true || !user.email_confirmed_at || !user.email) throw new Error('unauthorized');
    // Server-side revocation check, backed by actual active provider sessions and account status.
    // Fail closed on timeout, false, or provider failure. No cached client flags.
    if (await isSessionActive({ accountId: user.id, sessionId: claims.session_id }) !== true) throw new Error('unauthorized');
    const mfaAt = claims.aal === 'aal2' && Array.isArray(claims.amr)
      ? Math.max(0, ...claims.amr.filter(m => m && m.method === 'totp' && Number.isSafeInteger(m.timestamp)).map(m => m.timestamp))
      : 0;
    const identity = Object.freeze({ accountId: user.id, verified: true, disabled: false, mfaAt });
    if (admin && !canAdminister(identity, ownerAccountId, now)) throw new Error('admin_forbidden');
    return identity;
  }
  return Object.freeze({
    authenticate,
    async complimentaryLease(authorization, deviceKey, privateKey) {
      // This adapter assumes device proof-of-possession has ALREADY been verified by the server.
      // Device keys must not be taken directly from arbitrary request body fields.
      const identity = await authenticate(authorization);
      return issueOwnerLease({ identity, ownerAccountId, deviceKey, privateKey });
    },
  });
}
