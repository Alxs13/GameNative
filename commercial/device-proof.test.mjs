import { test } from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync, sign } from 'node:crypto';
import { createDeviceProof, deviceFingerprint, challengeMessage } from './device-proof.mjs';
import { createLeaseService } from './lease-service.mjs';
import { verifyLease, PLAN } from './entitlements.mjs';

function fixture(accountId = 'owner') {
  const { privateKey, publicKey } = generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const publicSpki = publicKey.export({ type: 'spki', format: 'der' }).toString('base64url');
  const fingerprint = deviceFingerprint(publicSpki);
  let now = 1700000000;
  const rows = new Map();
  const device = { accountId, publicSpki, revoked: false };
  const store = {
    getDevice: async (a, f) => a === accountId && f === fingerprint ? device : null,
    insertChallenge: async row => { rows.set(row.id, row); },
    getChallenge: async id => rows.get(id),
    consumeChallenge: async (row, at) => rows.get(row.id) === row && row.expiresAt > at && rows.delete(row.id),
  };
  const verifier = createDeviceProof({ store, clock: () => now });
  const proof = async () => {
    const c = await verifier.create(accountId, fingerprint);
    return { id: c.id, fingerprint, signature: sign('sha256', challengeMessage(c), privateKey).toString('base64url') };
  };
  return { verifier, proof, fingerprint, device, advance: seconds => { now += seconds; } };
}
test('device proof is account-bound and single use', async () => {
  const f = fixture();
  const p = await f.proof();
  await assert.rejects(f.verifier.verify('other', p));
  assert.equal(await f.verifier.verify('owner', p), f.fingerprint);
  await assert.rejects(f.verifier.verify('owner', p));
});
test('forged, expired and revoked devices fail closed', async () => {
  const f = fixture();
  const p = await f.proof();
  await assert.rejects(f.verifier.verify('owner', { ...p, signature: 'AAAA' }));
  f.advance(121);
  await assert.rejects(f.verifier.verify('owner', p));
  f.device.revoked = true;
  await assert.rejects(f.verifier.create('owner', f.fingerprint));
});
test('owner receives complimentary lease only after device verification', async () => {
  const f = fixture();
  const { privateKey, publicKey } = generateKeyPairSync('ed25519');
  const service = createLeaseService({ auth: { authenticate: async () => ({ accountId: 'owner', verified: true }) }, deviceProof: f.verifier, getSubscription: async () => null, ownerAccountId: 'owner', signingKey: privateKey });
  const p = await f.proof();
  const lease = await service.issue('ignored-test-token', p);
  assert.equal(verifyLease(lease, { publicKey, accountId: 'owner', deviceKey: f.fingerprint }).allowed, true);
  await assert.rejects(service.issue('ignored-test-token', p));
});
test('ordinary player requires paid subscription and valid proof', async () => {
  const f = fixture('player');
  const { privateKey } = generateKeyPairSync('ed25519');
  const service = createLeaseService({ auth: { authenticate: async () => ({ accountId: 'player', verified: true }) }, deviceProof: f.verifier, getSubscription: async () => ({ accountId: 'player', planId: PLAN.id, status: 'past_due', paidThrough: 2000000000 }), ownerAccountId: 'owner', signingKey: privateKey });
  await assert.rejects(service.issue('ignored-test-token', await f.proof()), /subscription_inactive/);
});
