const PREFIX = '/v1/command/';
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const FP = /^[a-f0-9]{64}$/;
export function createCommandClient({ getAccessToken, fetcher = globalThis.fetch }) {
  if (typeof getAccessToken !== 'function') throw new Error('identity_unavailable');
  async function request(path, body) {
    const token = await getAccessToken();
    if (typeof token !== 'string' || token.length > 16377 || !/^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$/.test(token)) throw new Error('unauthorized');
    const response = await fetcher(PREFIX + path, {
      method: body === undefined ? 'GET' : 'POST',
      headers: { Authorization: 'Bearer ' + token, Accept: 'application/json', ...(body === undefined ? {} : {'Content-Type':'application/json'}) },
      body: body === undefined ? undefined : JSON.stringify(body),
      credentials: 'omit', cache: 'no-store', redirect: 'error', referrerPolicy: 'no-referrer',
      signal: AbortSignal.timeout(15000),
    });
    if (!response.ok) throw new Error(({401:'unauthorized',403:'admin_forbidden',429:'rate_limited'})[response.status] ?? 'request_failed');
    if (!response.headers.get('content-type')?.startsWith('application/json')) throw new Error('invalid_response');
    return response.json();
  }
  return Object.freeze({
    async summary() {
      const row = await request('summary');
      const keys = ['paidSubscriptions','pastDueSubscriptions','activeDevices','pendingPaymentEvents'];
      if (!row || keys.some(k => !Number.isSafeInteger(row[k]) || row[k]<0)) throw new Error('invalid_response');
      return Object.fromEntries(keys.map(k=>[k,row[k]]));
    },
    async audit() {
      const rows = await request('audit?limit=20');
      if (!Array.isArray(rows) || rows.length>20 || rows.some(r=>!r || typeof r.action!=='string' || r.action.length>100 || !['allowed','denied','failed'].includes(r.outcome) || typeof r.createdAt!=='string' || !Number.isFinite(Date.parse(r.createdAt)))) throw new Error('invalid_response');
      return rows;
    },
    async revokeDevice(accountId,fingerprint) {
      if (typeof accountId!=='string'||typeof fingerprint!=='string'||!UUID.test(accountId)||!FP.test(fingerprint)) throw new Error('invalid_device');
      const row = await request('devices/revoke',{accountId,fingerprint});
      if (typeof row?.revoked!=='boolean') throw new Error('invalid_response');
      return row.revoked;
    },
  });
}
