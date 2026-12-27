import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createCommandHandler } from './command-http.mjs';
const url = 'https://example.invalid/v1/command/';
const auth = { authorization: 'Bearer test.token.sig' };
const player = '00000000-0000-4000-8000-000000000002';
function fixture({ error } = {}) {
  const calls = [];
  const handle = createCommandHandler({ command: {
    summary: async token => { calls.push(['summary', token]); if (error) throw new Error(error); return { paidSubscriptions: 2 }; },
    audit: async (token, limit) => { calls.push(['audit', limit]); if (limit > 100) throw new Error('invalid_limit'); return []; },
    revokeDevice: async (token, body) => { calls.push(['revoke', body]); return { revoked: true }; },
  } });
  return { handle, calls };
}
test('summary uses bearer identity and prevents caching', async () => {
  const f = fixture();
  const response = await f.handle(new Request(url + 'summary', { headers: auth }));
  assert.equal(response.status, 200);
  assert.equal(response.headers.get('cache-control'), 'no-store, private');
  assert.equal(response.headers.has('access-control-allow-origin'), false);
  assert.deepEqual(await response.json(), { paidSubscriptions: 2 });
  assert.deepEqual(f.calls, [['summary', auth.authorization]]);
});
test('unknown routes, methods and missing authorization never invoke commands', async () => {
  const f = fixture();
  assert.equal((await f.handle(new Request(url + 'unknown', { headers: auth }))).status, 404);
  assert.equal((await f.handle(new Request(url + 'summary', { method: 'POST', headers: auth }))).status, 405);
  assert.equal((await f.handle(new Request(url + 'summary'))).status, 401);
  assert.deepEqual(f.calls, []);
});
test('audit rejects malformed, duplicate and out-of-range limits', async () => {
  const f = fixture();
  for (const query of ['?limit=1&limit=2', '?limit=NaN', '?limit=0', '?limit=101', '?owner=me']) {
    assert.equal((await f.handle(new Request(url + 'audit' + query, { headers: auth }))).status, 400);
  }
  assert.equal((await f.handle(new Request(url + 'audit?limit=10', { headers: auth }))).status, 200);
  assert.deepEqual(f.calls.at(-1), ['audit', 10]);
});
test('device revocation validates body and size, rejects spoofed actors', async () => {
  const f = fixture();
  const send = (body, type = 'application/json') => f.handle(new Request(url + 'devices/revoke', {
    method: 'POST', headers: { ...auth, 'content-type': type }, body,
  }));
  const data = { accountId: player, fingerprint: 'a'.repeat(64) };
  assert.equal((await send(JSON.stringify({ ...data, actorId: player }))).status, 400);
  assert.equal((await send('{')).status, 400);
  assert.equal((await send('x'.repeat(4097))).status, 413);
  assert.equal((await send(JSON.stringify(data), 'text/plain')).status, 415);
  assert.equal((await send(JSON.stringify(data))).status, 200);
  assert.deepEqual(f.calls, [['revoke', data]]);
});
test('authentication failures map to denial; unexpected errors are redacted', async () => {
  for (const [error, status, code] of [['admin_forbidden',403,'admin_forbidden'], ['rate_limited',429,'rate_limited'], ['database secret',500,'internal_error']]) {
    const response = await fixture({ error }).handle(new Request(url + 'summary', { headers: auth }));
    assert.equal(response.status, status);
    assert.deepEqual(await response.json(), { error: code });
  }
});
