import { readFile } from 'node:fs/promises';
import { createCommandHandler } from './command-http.mjs';

const assets = new Map([
  ['/command/', ['index.html', 'text/html; charset=utf-8']],
  ['/command/command.css', ['command.css', 'text/css; charset=utf-8']],
  ['/command/entry.mjs', ['entry.mjs', 'text/javascript; charset=utf-8']],
  ['/command/client.mjs', ['client.mjs', 'text/javascript; charset=utf-8']],
  ['/command/identity-provider.mjs', ['identity-provider.mjs', 'text/javascript; charset=utf-8']],
]);
const headers = {
  'Cache-Control': 'no-store, private',
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'no-referrer',
  'X-Frame-Options': 'DENY',
  'X-Robots-Tag': 'noindex, nofollow',
  'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
  'Content-Security-Policy': "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'none'; form-action 'none'",
};
function response(status, body = null, extra = {}) {
  return new Response(body, { status, headers: { ...headers, ...extra } });
}
// Fetch-compatible composition; no listener, production identity or public deployment.
export function createCommandGateway({ command }) {
  const api = createCommandHandler({ command });
  return async request => {
    const url = new URL(request.url);
    if (url.pathname.startsWith('/v1/command/')) return api(request);
    if (url.search) return response(404);
    if (url.pathname === '/command') {
      if (!['GET', 'HEAD'].includes(request.method)) return response(405, null, { Allow: 'GET, HEAD' });
      return response(308, null, { Location: '/command/' });
    }
    const asset = assets.get(url.pathname);
    if (!asset) return response(404);
    if (!['GET', 'HEAD'].includes(request.method)) return response(405, null, { Allow: 'GET, HEAD' });
    try {
      const bytes = await readFile(new URL('./command-ui/' + asset[0], import.meta.url));
      return response(200, request.method === 'HEAD' ? null : bytes, { 'Content-Type': asset[1] });
    } catch {
      return response(503);
    }
  };
}
