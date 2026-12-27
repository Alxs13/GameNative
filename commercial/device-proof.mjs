import { createHash, createPublicKey, randomBytes, randomUUID, verify } from 'node:crypto';

const TTL = 120;
const nowSeconds = () => Math.floor(Date.now() / 1000);
const validId = s => typeof s === 'string' && /^[A-Za-z0-9_-]{1,128}$/.test(s);
const validFingerprint = s => typeof s === 'string' && /^[a-f0-9]{64}$/.test(s);
function decode(s, max) {
  if (typeof s !== 'string' || !/^[A-Za-z0-9_-]+$/.test(s) || s.length > max) throw new Error('invalid_encoding');
  const b = Buffer.from(s, 'base64url');
  if (b.toString('base64url') !== s) throw new Error('invalid_encoding');
  return b;
}
function keyAndFingerprint(publicSpki) {
  const key = createPublicKey({ key: decode(publicSpki, 512), type: 'spki', format: 'der' });
  if (key.asymmetricKeyType !== 'ec' || key.asymmetricKeyDetails?.namedCurve !== 'prime256v1') throw new Error('invalid_device_key');
  const fingerprint = createHash('sha256').update(key.export({ type: 'spki', format: 'der' })).digest('hex');
  return { key, fingerprint };
}
export function deviceFingerprint(publicSpki) { return keyAndFingerprint(publicSpki).fingerprint; }
export function challengeMessage(challenge) {
  return Buffer.from(JSON.stringify(['bee-games-device-proof-v1', challenge.accountId, challenge.fingerprint, challenge.id, challenge.nonce, challenge.expiresAt]), 'utf8');
}

// Storage adapter must use trusted database rows, not request body. consumeChallenge must be
// atomic (DELETE ... WHERE id/account/fingerprint/nonce/expiry match RETURNING id).
export function createDeviceProof({ store, clock = nowSeconds }) {
  async function registered(accountId, fingerprint) {
    if (!validId(accountId) || !validFingerprint(fingerprint)) throw new Error('invalid_device');
    const row = await store.getDevice(accountId, fingerprint);
    if (!row || row.accountId !== accountId || row.revoked === true) throw new Error('device_not_registered');
    const parsed = keyAndFingerprint(row.publicSpki);
    if (parsed.fingerprint !== fingerprint) throw new Error('invalid_device_key');
    return parsed.key;
  }
  return Object.freeze({
    async create(accountId, fingerprint) {
      await registered(accountId, fingerprint);
      const challenge = { accountId, fingerprint, id: randomUUID(), nonce: randomBytes(32).toString('base64url'), expiresAt: clock() + TTL };
      await store.insertChallenge(challenge);
      return challenge;
    },
    async verify(accountId, proof) {
      if (!proof || !validId(proof.id) || !validFingerprint(proof.fingerprint)) throw new Error('invalid_proof');
      const key = await registered(accountId, proof.fingerprint);
      const challenge = await store.getChallenge(proof.id);
      if (!challenge || challenge.id !== proof.id || challenge.accountId !== accountId ||
          challenge.fingerprint !== proof.fingerprint || !Number.isSafeInteger(challenge.expiresAt) ||
          challenge.expiresAt <= clock() || challenge.expiresAt > clock() + TTL) throw new Error('invalid_challenge');
      if (!verify('sha256', challengeMessage(challenge), key, decode(proof.signature, 256))) throw new Error('invalid_signature');
      if (await store.consumeChallenge(challenge, clock()) !== true) throw new Error('challenge_consumed');
      return proof.fingerprint;
    },
  });
}
