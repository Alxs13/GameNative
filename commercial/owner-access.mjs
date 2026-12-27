import { issueLease, PLAN, MAX_OFFLINE_SECONDS } from './entitlements.mjs';

// Server-only policy. authenticatedIdentity must be produced by a verified auth provider,
// not request JSON. ownerAccountId must be protected server configuration, never a RUT.
export function isOwner(authenticatedIdentity, ownerAccountId) {
  return typeof ownerAccountId === 'string' && ownerAccountId.length > 0 &&
    authenticatedIdentity?.accountId === ownerAccountId &&
    authenticatedIdentity?.verified === true &&
    authenticatedIdentity?.disabled !== true;
}

export function canAdminister(identity, ownerAccountId, now = Math.floor(Date.now() / 1000)) {
  const mfaAt = identity?.mfaAt;
  return isOwner(identity, ownerAccountId) && Number.isSafeInteger(mfaAt) &&
    mfaAt <= now && now - mfaAt <= 300;
}

export function issueOwnerLease({ identity, ownerAccountId, deviceKey, privateKey, now = Math.floor(Date.now() / 1000) }) {
  if (!isOwner(identity, ownerAccountId)) throw new Error('owner_required');
  return issueLease({
    accountId: identity.accountId, deviceKey, privateKey, now,
    subscription: { accountId: identity.accountId, planId: PLAN.id, status: 'active', paidThrough: now + MAX_OFFLINE_SECONDS },
  });
}
