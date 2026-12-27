import { sign, verify } from 'node:crypto';

export const PLAN = Object.freeze({ id: 'nexus-pro-monthly', currency: 'USD', amountMinor: 1000, interval: 'month' });
export const MAX_OFFLINE_SECONDS = 7 * 24 * 60 * 60;
const ISSUER = 'bee-games';
const AUDIENCE = 'nexus-pro';
const nowSeconds = () => Math.floor(Date.now() / 1000);
const validText = value => typeof value === 'string' && value.length > 0 && value.length <= 256;
const validTime = value => Number.isSafeInteger(value) && value >= 0;

// Only use a subscription row obtained from verified provider events and a trusted database.
// The account ID and device key fingerprint must come from authenticated server-side context.
export function issueLease({ subscription, accountId, deviceKey, privateKey, now = nowSeconds() }) {
  if (!validText(accountId) || !validText(deviceKey) || !validTime(now)) throw new Error('invalid_context');
  if (!subscription || subscription.accountId !== accountId ||
      subscription.planId !== PLAN.id || subscription.revoked === true ||
      !['active', 'cancelled_at_period_end'].includes(subscription.status) ||
      !validTime(subscription.paidThrough) || subscription.paidThrough <= now) {
    throw new Error('subscription_inactive');
  }
  const payload = {
    iss: ISSUER, aud: AUDIENCE, sub: accountId, device: deviceKey, plan: PLAN.id,
    iat: now, exp: Math.min(subscription.paidThrough, now + MAX_OFFLINE_SECONDS),
  };
  const body = Buffer.from(JSON.stringify(payload)).toString('base64url');
  const signature = sign(null, Buffer.from(body), privateKey).toString('base64url');
  return body + '.' + signature;
}

// Reference verifier: Android integration must independently validate signature, time and device.
export function verifyLease(token, { publicKey, accountId, deviceKey, now = nowSeconds() }) {
  try {
    if (typeof token !== 'string' || token.length > 8192 || !validTime(now) ||
        !validText(accountId) || !validText(deviceKey)) return { allowed: false };
    const parts = token.split('.');
    if (parts.length !== 2 || parts.some(p => !/^[A-Za-z0-9_-]+$/.test(p))) return { allowed: false };
    const [body, sig] = parts;
    if (!verify(null, Buffer.from(body), publicKey, Buffer.from(sig, 'base64url'))) return { allowed: false };
    const p = JSON.parse(Buffer.from(body, 'base64url').toString('utf8'));
    if (p.iss !== ISSUER || p.aud !== AUDIENCE || p.plan !== PLAN.id ||
        p.sub !== accountId || p.device !== deviceKey || !validTime(p.iat) || !validTime(p.exp) ||
        p.iat > now || p.exp <= now || p.exp <= p.iat || p.exp - p.iat > MAX_OFFLINE_SECONDS) return { allowed: false };
    return { allowed: true, expiresAt: p.exp };
  } catch { return { allowed: false }; }
}
