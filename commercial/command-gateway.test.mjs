import test from 'node:test';
import assert from 'node:assert/strict';
import { createCommandGateway } from './command-gateway.mjs';

const command = {
  summary: async () => { throw new Error('admin_forbidden'); },
  audit: async () => [],
  revokeDevice: async () => false,
};
const gateway = createCommandGateway({ command });
const req = (path, options) => gateway(new Request('https://command.example' + path, options));

test('command gateway serves only allowlisted UI with strict no-store and CSP', async () => {
  const r = await req('/command/');
  assert.equal(r.status, 200);
  assert.match(r.headers.get('content-type'), /text\/html/);
  assert.match(r.headers.get('cache-control'), /no-store/);
  assert.match(r.headers.get('content-security-policy'), /frame-ancestors 'none'/);
  assert.match(await r.text(), /Command Center/);
  for (const path of ['command.css','entry.mjs','client.mjs','identity-provider.mjs']) {
    assert.equal((await req('/command/' + path)).status, 200);
  }
});
test('command gateway redirects canonical path and supports HEAD', async () => {
  const r = await req('/command');
  assert.equal(r.status, 308);
  assert.equal(r.headers.get('location'), '/command/');
  const head = await req('/command/', {method:'HEAD'});
  assert.equal(head.status, 200);
  assert.equal(await head.text(), '');
  assert.equal((await req('/command/', {method:'POST'})).status, 405);
});
test('command gateway refuses unrelated files and paths', async () => {
  for (const path of ['/','/commercial/schema-review.sql','/command/../command-http.mjs','/command/%2e%2e/owner-access.mjs','/command/unknown.mjs','/command/?token=secret']) {
    assert.equal((await req(path)).status, 404);
  }
});
test('command gateway preserves API authentication and authorization', async () => {
  assert.equal((await req('/v1/command/summary')).status, 401);
  const r = await req('/v1/command/summary', {headers:{Authorization:'Bearer abc.def.ghi'}});
  assert.equal(r.status, 403);
  assert.deepEqual(await r.json(), {error:'admin_forbidden'});
  assert.equal((await req('/v1/command/unknown')).status, 404);
});
