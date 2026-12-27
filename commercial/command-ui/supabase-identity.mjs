// The deployment supplies the official, locally bundled Supabase SDK.
// No persistent token storage, password logging or implicit enrollment.
export function createIdentityAdapter({ createClient, projectUrl, publishableKey, requestCredentials, requestTotp }) {
  if (typeof createClient !== 'function' || typeof requestCredentials !== 'function' ||
      typeof requestTotp !== 'function' || !/^https:\/\/[a-z0-9]+\.supabase\.co$/.test(projectUrl ?? '') ||
      !/^sb_publishable_[A-Za-z0-9_-]+$/.test(publishableKey ?? '')) throw new Error('identity_unavailable');
  let sdk = null, token = null, until = 0, generation = 0, signingIn = false;
  const clear = () => { token = null; until = 0; };
  async function signOut() {
    generation++; clear();
    const current = sdk; sdk = null;
    if (current) {
      const result = await current.auth.signOut({ scope: 'local' });
      if (result.error) throw new Error('signout_unconfirmed');
    }
  }
  async function signInWithMfa() {
    if (signingIn) throw new Error('identity_busy');
    signingIn = true;
    let revision;
    try {
      await signOut();
      revision = generation;
      const credentials = await requestCredentials();
      if (revision !== generation || !credentials || typeof credentials.email !== 'string' ||
          typeof credentials.password !== 'string' || !credentials.email.trim() || !credentials.password) throw new Error('unauthorized');
      const current = createClient(projectUrl, publishableKey, {
        auth: { persistSession: false, autoRefreshToken: false, detectSessionInUrl: false }
      });
      sdk = current;
      const login = await current.auth.signInWithPassword({email:credentials.email.trim(),password:credentials.password});
      if (revision !== generation || login.error || !login.data?.user?.email_confirmed_at) throw new Error('unauthorized');
      const factors = await current.auth.mfa.listFactors();
      if (revision !== generation || factors.error) throw new Error('unauthorized');
      const verified = (factors.data?.totp ?? []).filter(f => f.status === 'verified' && f.factor_type === 'totp');
      if (!verified.length) throw new Error('mfa_enrollment_required');
      const selection = await requestTotp(verified.map(f => ({id:f.id,name:f.friendly_name ?? 'Authenticator'})));
      if (revision !== generation || !selection || !verified.some(f => f.id === selection.factorId) ||
          typeof selection.code !== 'string' || !/^\d{6}$/.test(selection.code)) throw new Error('unauthorized');
      const result = await current.auth.mfa.challengeAndVerify({factorId:selection.factorId,code:selection.code});
      if (revision !== generation || result.error) throw new Error('unauthorized');
      const level = await current.auth.mfa.getAuthenticatorAssuranceLevel();
      if (revision !== generation || level.error || level.data?.currentLevel !== 'aal2') throw new Error('unauthorized');
      const session = await current.auth.getSession();
      const access = session.data?.session?.access_token;
      const expires = session.data?.session?.expires_at;
      const now = Math.floor(Date.now()/1000);
      if (revision !== generation || session.error || typeof access !== 'string' ||
          !/^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$/.test(access) ||
          !Number.isSafeInteger(expires) || expires <= now) throw new Error('unauthorized');
      token = access; until = Math.min(expires, now + 300);
    } catch (e) {
      if (revision === generation) await signOut().catch(() => {});
      throw new Error(e?.message === 'mfa_enrollment_required' ? 'mfa_enrollment_required' : 'unauthorized');
    } finally { signingIn = false; }
  }
  return Object.freeze({
    signInWithMfa,
    getAccessToken: async () => {
      if (until <= Math.floor(Date.now()/1000)) clear();
      return token;
    },
    signOut,
  });
}
