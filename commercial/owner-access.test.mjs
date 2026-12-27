import { test } from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync } from 'node:crypto';
import { isOwner, canAdminister, issueOwnerLease } from './owner-access.mjs';
import { verifyLease, MAX_OFFLINE_SECONDS } from './entitlements.mjs';
const now = 1700000000;
const ownerAccountId = 'verified-owner-uuid';
const owner = { accountId: ownerAccountId, verified: true, mfaAt: now };
test('only verified configured owner receives free access', () => {
  assert.equal(isOwner(owner, ownerAccountId), true);
  for (const identity of [{ ...owner, accountId: 'other' }, { ...owner, verified: false }, { ...owner, disabled: true }, { displayName: 'Owner' }]) {
    assert.equal(isOwner(identity, ownerAccountId), false);
  }
  assert.equal(isOwner(owner, ''), false);
});
test('admin requires recent MFA', () => {
  assert.equal(canAdminister(owner, ownerAccountId, now), true);
  assert.equal(canAdminister({ ...owner, mfaAt: now - 301 }, ownerAccountId, now), false);
  assert.equal(canAdminister({ ...owner, mfaAt: now + 1 }, ownerAccountId, now), false);
});
test('complimentary owner lease works without payment and expires for renewal', () => {
  const { privateKey, publicKey } = generateKeyPairSync('ed25519');
  const deviceKey = 'verified-device';
  const token = issueOwnerLease({ identity: owner, ownerAccountId, deviceKey, privateKey, now });
  assert.deepEqual(verifyLease(token, { publicKey, accountId: ownerAccountId, deviceKey, now }), { allowed: true, expiresAt: now + MAX_OFFLINE_SECONDS });
  assert.throws(() => issueOwnerLease({ identity: { ...owner, accountId: 'other' }, ownerAccountId, deviceKey, privateKey, now }), /owner_required/);
});
