import test from 'node:test';
import assert from 'node:assert/strict';
import {createCommandGateway} from './command-gateway.mjs';
import {initializeIdentity} from './command-ui/identity-provider.mjs';
const command={summary:async()=>({}),audit:async()=>[],revokeDevice:async()=>false};
const config={projectUrl:'https://example.supabase.co',publishableKey:'sb_publishable_test'};
const get=(gateway,path)=>gateway(new Request('https://example.invalid'+path));
test('locked preview exposes no configuration or SDK',async()=>{
 const g=createCommandGateway({command});
 assert.deepEqual(await (await get(g,'/command/config.json')).json(),{enabled:false});
 assert.equal((await get(g,'/command/sdk.mjs')).status,404);
});
test('production browser gets public config only and scoped CSP',async()=>{
 const g=createCommandGateway({command,identity:{...config,ownerAccountId:'private',databaseUrl:'private'}});
 assert.deepEqual(await (await get(g,'/command/config.json')).json(),{enabled:true,...config});
 assert.match((await get(g,'/command/')).headers.get('content-security-policy'),/connect-src 'self' https:\/\/example\.supabase\.co/);
 assert.equal((await get(g,'/command/login-dialog.mjs')).status,200);
});
test('browser adapter never loads SDK if disabled or unsafe',async()=>{
 for(const body of [{enabled:false},{enabled:true,...config,publishableKey:'sb_secret_test'}]){
  const identity=await initializeIdentity({fetcher:async()=>Response.json(body),loadSdk:()=>{throw Error('unexpected');}});
  assert.equal(identity,null);
 }
});
test('configured browser initializes without requesting credentials until interaction',async()=>{
 let loaded=0;
 const identity=await initializeIdentity({fetcher:async()=>Response.json({enabled:true,...config}),loadSdk:async()=>{loaded++;return {createClient:()=>{throw Error('unexpected');}};},dialogFactory:()=>({requestCredentials:()=>{},requestTotp:()=>{}})});
 assert.equal(loaded,1);assert.equal(await identity.getAccessToken(),null);
});
