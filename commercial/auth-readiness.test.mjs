import test from 'node:test';
import assert from 'node:assert/strict';
import { createAuthReadiness, withAuthReadiness } from './auth-readiness.mjs';
const config={projectUrl:'https://example.supabase.co',publishableKey:'sb_publishable_test'};
test('checks actual configured auth endpoint and caches result without returning provider settings',async()=>{
 let calls=0;
 const handle=withAuthReadiness(async()=>new Response('gateway'),{...config,fetcher:async(url,options)=>{
  calls++;assert.equal(url,config.projectUrl+'/auth/v1/settings');assert.equal(options.headers.apikey,config.publishableKey);assert.equal(options.redirect,'error');
  return Response.json({external:{email:true},sensitiveTestField:'not exposed'});
 }});
 const req=()=>new Request('https://preview.example/readyz');
 const result=await handle(req());assert.equal(result.status,200);
 assert.deepEqual(await result.json(),{authProvider:'reachable',adminAccess:'locked'});
 await handle(req());assert.equal(calls,1);
 assert.equal(await (await handle(new Request('https://preview.example/command/'))).text(),'gateway');
});
test('fails closed when missing configuration, invalid provider or email disabled',async()=>{
 for(const opts of [{},{...config,fetcher:async()=>Response.json({external:{email:false}})},{...config,fetcher:async()=>{throw Error('offline')}}]){
  const handler=withAuthReadiness(()=>{},opts);assert.equal((await handler(new Request('https://preview.example/readyz'))).status,503);
 }
 assert.throws(()=>createAuthReadiness({...config,publishableKey:'sb_secret_test'}));
});
