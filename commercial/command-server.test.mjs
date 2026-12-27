import test from 'node:test';
import assert from 'node:assert/strict';
import { once } from 'node:events';
import { createHttpServer } from './command-server.mjs';
import { createCommandGateway } from './command-gateway.mjs';

test('HTTP transport serves locked gateway, health and security boundaries',async()=>{
 const denied=async()=>{throw new Error('unauthorized')};
 const gateway=createCommandGateway({command:{summary:denied,audit:denied,revokeDevice:denied}});
 const server=createHttpServer({handle:gateway,origin:'https://fixed.example'});
 server.listen(0,'127.0.0.1');await once(server,'listening');
 const base='http://127.0.0.1:'+server.address().port;
 try{
  const h=await fetch(base+'/healthz');assert.equal(h.status,200);assert.equal(await h.text(),'ok');
  const page=await fetch(base+'/command/');assert.equal(page.status,200);assert.match(await page.text(),/Command Center/);assert.match(page.headers.get('content-security-policy'),/frame-ancestors 'none'/);
  assert.equal((await fetch(base+'/v1/command/summary')).status,401);
  assert.equal((await fetch(base+'/v1/command/summary',{headers:{authorization:'Bearer a.b.c'}})).status,401);
  assert.equal((await fetch(base+'/commercial/schema-review.sql')).status,404);
  assert.equal((await fetch(base+'/command/',{method:'DELETE'})).status,405);
  assert.equal((await fetch(base+'/v1/command/devices/revoke',{method:'POST',body:'x'.repeat(4097)})).status,413);
 }finally{server.closeAllConnections();await new Promise(resolve=>server.close(resolve));}
});
