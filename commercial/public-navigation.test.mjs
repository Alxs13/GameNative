import test from 'node:test';
import assert from 'node:assert/strict';
import {once} from 'node:events';
import {createHttpServer} from './command-server.mjs';
import {createCommandGateway} from './command-gateway.mjs';
import {withAccountRegistration} from './account-registration.mjs';
import {withPublicNavigation} from './public-navigation.mjs';
test('public browser entrypoints work through the full HTTP server',async()=>{
 const denied=async()=>{throw Error('unauthorized')};
 const gateway=createCommandGateway({command:{summary:denied,audit:denied,revokeDevice:denied}});
 const server=createHttpServer({handle:withPublicNavigation(withAccountRegistration(gateway,{enabled:true,projectUrl:'https://example.supabase.co',publishableKey:'sb_publishable_test'})),origin:'https://fixed.example'});
 server.listen(0,'127.0.0.1');await once(server,'listening');
 const base='http://127.0.0.1:'+server.address().port;
 try{
  for(const p of ['/','/account','/account/?unexpected=1']){
   const r=await fetch(base+p,{redirect:'manual'});assert.equal(r.status,302);assert.equal(r.headers.get('location'),'/account/');
  }
  for(const p of ['/account/','/account/security/','/command/']){
   const r=await fetch(base+p);assert.equal(r.status,200);assert.match(r.headers.get('content-type'),/text\/html/);assert.match(await r.text(),/Bee Games/);
  }
  const r=await fetch(base+'/account/config.json');assert.equal((await r.json()).enabled,true);
  const unknown=await fetch(base+'/missing',{headers:{accept:'text/html'}});assert.equal(unknown.status,404);assert.match(await unknown.text(),/Página no encontrada/);
  assert.equal((await fetch(base+'/v1/command/summary',{headers:{accept:'text/html'}})).status,401);
  assert.equal((await fetch(base+'/account/',{method:'POST',body:'password=example'})).status,405);
  assert.equal((await fetch(base+'/commercial/schema-review.sql')).status,404);
 }finally{server.closeAllConnections();await new Promise(resolve=>server.close(resolve));}
});
test('HTML route failures return a visible error without exposing exception',async()=>{
 const h=withPublicNavigation(async()=>{throw Error('private information')});
 const r=await h(new Request('https://example.invalid/account/'));
 assert.equal(r.status,503);const body=await r.text();assert.match(body,/temporalmente no disponible/);assert.ok(!body.includes('private information'));
});
