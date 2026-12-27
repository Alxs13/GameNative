import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createAuthBoundary } from './auth-boundary.mjs';
const issuer = 'https://example.supabase.co/auth/v1';
const ownerAccountId = 'owner-uuid';
const token = 'Bearer a.b.c';
const now = () => Math.floor(Date.now()/1000);
function boundary({ claims = {}, user = {}, active = true, error = null } = {}) {
  return createAuthBoundary({
    issuer, ownerAccountId,
    isSessionActive: async () => active,
    createAuthClient: () => ({ auth: {
      getClaims: async () => ({ error, data: { claims: { iss: issuer, aud: 'authenticated', sub: ownerAccountId, session_id: 'session', exp: now() + 60, aal: 'aal2', amr: [{ method: 'totp', timestamp: now() }], ...claims } } }),
      getUser: async () => ({ error: null, data: { user: { id: ownerAccountId, email: 'test@example.invalid', email_confirmed_at: 'verified', ...user } } }),
    } }),
  });
}
test('admin requires server-verified owner plus fresh MFA', async () => {
  assert.equal((await boundary().authenticate(token, { admin: true })).accountId, ownerAccountId);
  await assert.rejects(boundary({ claims: { aal: 'aal1' } }).authenticate(token, { admin: true }), /admin_forbidden/);
  await assert.rejects(boundary({ claims: { amr: [{ method: 'totp', timestamp: now()-600 }] } }).authenticate(token, { admin: true }), /admin_forbidden/);
  await assert.rejects(boundary({ claims: { sub: 'other' }, user: { id: 'other' } }).authenticate(token, { admin: true }), /admin_forbidden/);
});
test('invalid, revoked, mismatched, or unverified sessions fail closed', async () => {
  for (const config of [
    { active: false }, { error: new Error('bad token') }, { claims: { iss: 'https://wrong.invalid' } },
    { claims: { exp: now()-1 } }, { user: { id: 'wrong' } }, { user: { email_confirmed_at: null } },
  ]) await assert.rejects(boundary(config).authenticate(token), /unauthorized/);
  await assert.rejects(boundary().authenticate('not-a-token'), /unauthorized/);
});
