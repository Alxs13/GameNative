import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createCommandClient } from './command-ui/client.mjs';
import { sessionProvider } from './command-ui/identity-provider.mjs';
const response = (data,status=200)=>new Response(JSON.stringify(data),{status,headers:{'Content-Type':'application/json'}});
test('default deployment remains locked',()=>assert.equal(sessionProvider,null));
test('summary uses same-origin route and does not cache or redirect credentials',async()=>{
 const client=createCommandClient({getAccessToken:async()=>'a.b.c',fetcher:async(url,options)=>{
  assert.equal(url,'/v1/command/summary');assert.equal(options.credentials,'omit');assert.equal(options.redirect,'error');assert.equal(options.cache,'no-store');assert.equal(options.headers.Authorization,'Bearer a.b.c');
  return response({paidSubscriptions:1,pastDueSubscriptions:0,activeDevices:3,pendingPaymentEvents:0,secret:'not returned'});
 }});
 assert.deepEqual(await client.summary(),{paidSubscriptions:1,pastDueSubscriptions:0,activeDevices:3,pendingPaymentEvents:0});
});
test('missing identity and invalid device never make a network request',async()=>{
 const client=createCommandClient({getAccessToken:async()=>null,fetcher:async()=>{throw Error('unexpected request')}});
 await assert.rejects(client.summary(),/unauthorized/);await assert.rejects(client.revokeDevice('../bad','x'),/invalid_device/);
});
test('server denies access and malformed metrics fail closed',async()=>{
 for(const [r,error] of [[response({},403),'admin_forbidden'],[response({paidSubscriptions:-1}),'invalid_response']]){
  const client=createCommandClient({getAccessToken:async()=>'a.b.c',fetcher:async()=>r});await assert.rejects(client.summary(),new RegExp(error));
 }
});
