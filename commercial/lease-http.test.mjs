import test from 'node:test';
import assert from 'node:assert/strict';
import {createLeaseHandler} from './lease-http.mjs';
import {createLeaseRepository} from './lease-repository.mjs';
const accountId='11111111-1111-4111-8111-111111111111',fingerprint='a'.repeat(64),id='22222222-2222-4222-8222-222222222222';
function fixture({allowed=true,authenticated=true}={}){
 let calls=0;
 const handler=createLeaseHandler({auth:{authenticate:async()=>authenticated?{accountId,verified:true}:null},rateLimit:async(a)=>{assert.equal(a,accountId);return allowed;},service:{challenge:async(a,f)=>{calls++;assert.equal(f,fingerprint);return {id};},issue:async(a,p)=>{calls++;assert.equal(p.id,id);return 'test-signed-lease';}}});
 return {handler,calls:()=>calls};
}
const req=(path,body,method='POST')=>new Request('https://bee.invalid'+path,{method,headers:{Authorization:'Bearer test','Content-Type':'application/json'},...(method==='POST'?{body:JSON.stringify(body)}:{})});
test('challenge and lease require authenticated, rate-limited exact input',async()=>{
 const f=fixture();
 const c=await f.handler(req('/v1/pro/challenge',{fingerprint}));assert.equal(c.status,200);assert.equal(c.headers.get('cache-control'),'no-store, private');
 const r=await f.handler(req('/v1/pro/lease',{id,fingerprint,signature:'abc'}));assert.equal(r.status,200);assert.deepEqual(await r.json(),{lease:'test-signed-lease'});
 assert.equal(f.calls(),2);
});
test('reject caller paid status, identity, oversized body, bad methods and query strings',async()=>{
 const f=fixture();
 for(const b of [{fingerprint,paid:true},{fingerprint,accountId},{fingerprint,id,signature:'abc',owner:true},{fingerprint:'x'.repeat(5000)}])assert.equal((await f.handler(req('/v1/pro/challenge',b))).status,400);
 assert.equal((await f.handler(req('/v1/pro/challenge',{fingerprint},'GET'))).status,405);
 assert.equal((await f.handler(req('/v1/pro/challenge?debug=1',{fingerprint}))).status,404);
 assert.equal(f.calls(),0);
});
test('unauthenticated and exhausted rate limits never reach service',async()=>{
 for(const [options,status] of [[{authenticated:false},401],[{allowed:false},429]]){const f=fixture(options);assert.equal((await f.handler(req('/v1/pro/challenge',{fingerprint}))).status,status);assert.equal(f.calls(),0);}
});
test('consumption is one conditional SQL statement and checks revocation and DB time',async()=>{
 let calls=0;const store=createLeaseRepository({query:async(sql,args)=>{calls++;assert.match(sql,/delete from/);assert.match(sql,/revoked_at is null/);assert.match(sql,/statement_timestamp/);assert.deepEqual(args,[id,accountId,fingerprint,'nonce',123,100]);return {rows:[]};}});
 assert.equal(await store.consumeChallenge({id,accountId,fingerprint,nonce:'nonce',expiresAt:123},100),false);assert.equal(calls,1);
});
