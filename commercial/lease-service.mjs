import { issueLease } from './entitlements.mjs';
import { isOwner, issueOwnerLease } from './owner-access.mjs';

// Dependencies are provisioned on the server. HTTP handlers must authenticate and rate-limit
// challenge creation and registration; no key or subscription status may come from the client.
export function createLeaseService({ auth, deviceProof, getSubscription, ownerAccountId, signingKey }) {
  if (!auth || !deviceProof || typeof getSubscription !== 'function' || !ownerAccountId ||
      signingKey?.type !== 'private' || signingKey.asymmetricKeyType !== 'ed25519') throw new Error('invalid_lease_configuration');
  return Object.freeze({
    async challenge(authorization, fingerprint) {
      const identity = await auth.authenticate(authorization);
      return deviceProof.create(identity.accountId, fingerprint);
    },
    async issue(authorization, proof) {
      const identity = await auth.authenticate(authorization);
      const deviceKey = await deviceProof.verify(identity.accountId, proof);
      if (isOwner(identity, ownerAccountId)) return issueOwnerLease({ identity, ownerAccountId, deviceKey, privateKey: signingKey });
      const subscription = await getSubscription(identity.accountId);
      return issueLease({ subscription, accountId: identity.accountId, deviceKey, privateKey: signingKey });
    },
  });
}
