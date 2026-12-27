// Fail closed until the deployment provides a real, audited identity adapter.
// Contract: signInWithMfa(), getAccessToken(), signOut(). Do not persist raw tokens
// in localStorage, URL parameters or logs. No password form or manual token input.
export const sessionProvider = null;
