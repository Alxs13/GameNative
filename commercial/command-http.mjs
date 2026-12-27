// Fetch API handler for the private Command Center. No deployment or public server by default.
const MAX_BODY = 4096;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const FP = /^[a-f0-9]{64}$/;
const routes = new Map([
  ['/v1/command/summary', 'GET'],
  ['/v1/command/audit', 'GET'],
  ['/v1/command/devices/revoke', 'POST'],
]);
const errors = new Map([
  ['unauthorized', 401], ['admin_forbidden', 403], ['owner_required', 403],
  ['rate_limited', 429], ['invalid_limit', 400], ['invalid_device', 400],
  ['invalid_body', 400], ['body_too_large', 413], ['unsupported_media_type', 415],
]);
function reply(status, payload, extra = {}) {
  return new Response(JSON.stringify(payload), { status, headers: {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store, private', 'Pragma': 'no-cache',
    'X-Content-Type-Options': 'nosniff', 'Referrer-Policy': 'no-referrer',
    'Content-Security-Policy': "default-src 'none'; frame-ancestors 'none'",
    ...extra,
  } });
}
async function readJson(request) {
  if (request.headers.get('content-type')?.split(';')[0].trim().toLowerCase() !== 'application/json') throw new Error('unsupported_media_type');
  const rawLength = request.headers.get('content-length');
  if (rawLength !== null && (!/^\d+$/.test(rawLength) || Number(rawLength) > MAX_BODY)) throw new Error('body_too_large');
  if (!request.body) throw new Error('invalid_body');
  const reader = request.body.getReader();
  const chunks = [];
  let size = 0;
  try {
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      size += value.byteLength;
      if (size > MAX_BODY) { await reader.cancel().catch(() => {}); throw new Error('body_too_large'); }
      chunks.push(value);
    }
  } finally { reader.releaseLock(); }
  try {
    const body = JSON.parse(new TextDecoder('utf-8', { fatal: true }).decode(Buffer.concat(chunks)));
    if (!body || typeof body !== 'object' || Array.isArray(body)) throw new Error('invalid_body');
    return body;
  } catch { throw new Error('invalid_body'); }
}

export function createCommandHandler({ command }) {
  if (!command || ['summary', 'audit', 'revokeDevice'].some(k => typeof command[k] !== 'function')) throw new Error('invalid_command_handler');
  return async function handle(request) {
    try {
      const url = new URL(request.url);
      const method = routes.get(url.pathname);
      if (!method) return reply(404, { error: 'not_found' });
      if (request.method !== method) return reply(405, { error: 'method_not_allowed' }, { Allow: method });
      const authorization = request.headers.get('authorization');
      if (!authorization || authorization.length > 16384 || !/^Bearer [A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$/.test(authorization)) {
        return reply(401, { error: 'unauthorized' }, { 'WWW-Authenticate': 'Bearer' });
      }
      // No cookie-based authorization, arbitrary origin access, client-supplied role or owner ID.
      if (url.pathname.endsWith('/summary')) {
        if (url.search) return reply(400, { error: 'invalid_query' });
        return reply(200, await command.summary(authorization));
      }
      if (url.pathname.endsWith('/audit')) {
        if ([...url.searchParams.keys()].some(k => k !== 'limit') || url.searchParams.getAll('limit').length > 1) return reply(400, { error: 'invalid_query' });
        const raw = url.searchParams.get('limit');
        if (raw !== null && !/^[1-9]\d{0,2}$/.test(raw)) return reply(400, { error: 'invalid_limit' });
        return reply(200, await command.audit(authorization, raw === null ? 20 : Number(raw)));
      }
      if (url.search) return reply(400, { error: 'invalid_query' });
      const body = await readJson(request);
      if (Object.keys(body).length !== 2 || !Object.hasOwn(body, 'accountId') || !Object.hasOwn(body, 'fingerprint') ||
          typeof body.accountId !== 'string' || typeof body.fingerprint !== 'string' ||
          !UUID.test(body.accountId) || !FP.test(body.fingerprint)) return reply(400, { error: 'invalid_device' });
      return reply(200, await command.revokeDevice(authorization, body));
    } catch (error) {
      const code = error instanceof Error ? error.message : '';
      const status = errors.get(code);
      // Never return internal errors, SQL, request headers, stack traces or credentials.
      return reply(status ?? 500, { error: status ? code : 'internal_error' }, status === 401 ? { 'WWW-Authenticate': 'Bearer' } : {});
    }
  };
}
