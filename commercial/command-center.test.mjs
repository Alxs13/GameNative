import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createCommandCenter, createCommandRepository } from './command-center.mjs';
const owner = '00000000-0000-4000-8000-000000000001';
const player = '00000000-0000-4000-8000-000000000002';
const now = 1700000000;
const fingerprint = 'a'.repeat(64);
function fixture({ identity = { accountId: owner, verified: true, mfaAt: now }, allowed = true } = {}) {
  const calls = [];
  const center = createCommandCenter({
    auth: { authenticate: async (_, options) => { assert.equal(options.admin, true); return identity; } },
    ownerAccountId: owner, clock: () => now, rateLimit: async () => allowed,
    repository: {
      summary: async () => { calls.push('summary'); return { paidSubscriptions: 2 }; },
      audit: async limit => { calls.push(limit); return []; },
      revokeDevice: async input => { calls.push(input); return true; },
    },
  });
  return { center, calls };
}
test('only verified owner with recent MFA can access command center', async () => {
  for (const identity of [{ accountId: player, verified: true, mfaAt: now }, { accountId: owner, verified: false, mfaAt: now }, { accountId: owner, verified: true, mfaAt: now-301 }]) {
    const f = fixture({ identity });
    await assert.rejects(f.center.summary('token'), /admin_forbidden/);
    assert.deepEqual(f.calls, []);
  }
  assert.deepEqual(await fixture().center.summary('token'), { paidSubscriptions: 2 });
});
test('limits and invalid targets fail before accessing repository', async () => {
  const f = fixture();
  await assert.rejects(f.center.audit('token', 101), /invalid_limit/);
  await assert.rejects(f.center.revokeDevice('token', { accountId: player, fingerprint: '../wrong' }), /invalid_device/);
  assert.deepEqual(f.calls, []);
  await assert.rejects(fixture({ allowed: false }).center.summary('token'), /rate_limited/);
});
test('actor is derived from identity, never caller input', async () => {
  const f = fixture();
  assert.deepEqual(await f.center.revokeDevice('token', { accountId: player, fingerprint, actorId: player }), { revoked: true });
  assert.deepEqual(f.calls, [{ actorId: owner, accountId: player, fingerprint }]);
});
test('device revocation clears pending challenges and records audit atomically', async () => {
  const calls = [];
  const db = { query: async (sql, args) => { calls.push([sql,args]); return { rowCount: 1 }; }, release: () => calls.push(['release']) };
  const repo = createCommandRepository({ connect: async () => db });
  assert.equal(await repo.revokeDevice({ actorId: owner, accountId: player, fingerprint }), true);
  assert.equal(calls[0][0], 'begin');
  assert.deepEqual(calls[1][1], [player,fingerprint]);
  assert.match(calls[2][0], /delete from bee_private.device_challenges/);
  assert.deepEqual(calls[3][1], [owner,'allowed']);
  assert.equal(calls[4][0], 'commit');
  assert.equal(calls[5][0], 'release');
});
test('database failure rolls back and releases connection', async () => {
  const calls = [];
  const db = { query: async sql => { calls.push(sql); if (sql.startsWith('insert')) throw new Error('db failure'); return { rowCount: 1 }; }, release: () => calls.push('release') };
  const repo = createCommandRepository({ connect: async () => db });
  await assert.rejects(repo.revokeDevice({ actorId: owner, accountId: player, fingerprint }), /db failure/);
  assert.deepEqual(calls.slice(-2), ['rollback','release']);
});
