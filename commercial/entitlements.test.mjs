import { test } from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync } from 'node:crypto';
import { issueLease, verifyLease, MAX_OFFLINE_SECONDS, PLAN } from './entitlements.mjs';
const { privateKey, publicKey } = generateKeyPairSync('ed25519');
const now = 1700000000;
const accountId = 'test-account';
const deviceKey = 'test-device-key-fingerprint';
const subscription = { accountId, planId: PLAN.id, status: 'active', paidThrough: now + 30 * 86400 };
const context = { accountId, deviceKey, now };
const issue = overrides => issueLease({ ...context, subscription, privateKey, ...overrides });
const check = (token, overrides) => verifyLease(token, { ...context, publicKey, ...overrides });
test('paid account gets a bounded seven-day lease', () => {
  assert.deepEqual(check(issue()), { allowed: true, expiresAt: now + MAX_OFFLINE_SECONDS });
});
test('lease never extends beyond paid period', () => {
  assert.equal(check(issue({ subscription: { ...subscription, paidThrough: now + 60 } })).expiresAt, now + 60);
});
test('expired, unpaid, refunded or other-account subscriptions are rejected', () => {
  for (const patch of [{ paidThrough: now }, { status: 'past_due' }, { revoked: true }, { accountId: 'different' }]) {
    assert.throws(() => issue({ subscription: { ...subscription, ...patch } }), /subscription_inactive/);
  }
});
test('cancellation at period end preserves remaining paid access', () => {
  assert.equal(check(issue({ subscription: { ...subscription, status: 'cancelled_at_period_end' } })).allowed, true);
});
test('expiry, wrong account, wrong device, wrong key and tampering fail closed', () => {
  const token = issue();
  assert.equal(check(token, { now: now + MAX_OFFLINE_SECONDS }).allowed, false);
  assert.equal(check(token, { accountId: 'another' }).allowed, false);
  assert.equal(check(token, { deviceKey: 'another' }).allowed, false);
  assert.equal(check(token, { publicKey: generateKeyPairSync('ed25519').publicKey }).allowed, false);
  const [body, sig] = token.split('.');
  const forged = JSON.parse(Buffer.from(body, 'base64url').toString());
  forged.exp += 100;
  assert.equal(check(Buffer.from(JSON.stringify(forged)).toString('base64url') + '.' + sig).allowed, false);
});
