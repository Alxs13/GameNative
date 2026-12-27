import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createCommandRateLimiter } from './command-rate-limit.mjs';
test('rate limiter uses fixed operation limits and an atomic bounded query', async () => {
  const calls = [];
  const check = createCommandRateLimiter({ query: async (sql, params) => { calls.push([sql, params]); return { rows: params[1] === 'summary' ? [{ hits: 1 }] : [] }; } });
  assert.equal(await check('owner','summary'), true);
  assert.equal(await check('owner','revoke_device'), false);
  assert.equal(await check('owner','unknown'), false);
  assert.equal(calls.length, 2);
  assert.deepEqual(calls[0][1], ['owner','summary',30]);
  assert.deepEqual(calls[1][1], ['owner','revoke_device',5]);
  assert.match(calls[0][0], /on conflict/);
  assert.match(calls[0][0], /hits < \$3/);
});
test('database outage fails closed', async () => {
  const check = createCommandRateLimiter({ query: async () => { throw new Error('offline'); } });
  await assert.rejects(check('owner','summary'), /offline/);
});
