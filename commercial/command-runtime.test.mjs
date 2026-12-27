import test from 'node:test';
import assert from 'node:assert/strict';
import { createSessionChecker, createCommandRuntime } from './command-runtime.mjs';

const owner='11111111-1111-4111-8111-111111111111';
const session='22222222-2222-4222-8222-222222222222';
const url='https://exampleproject.supabase.co';
const token='abc.def.ghi';

test('session checker binds both identifiers and requires boolean true', async () => {
  let calls=0;
  const check=createSessionChecker({query:async(sql,args)=>{
    calls++;assert.match(sql,/not_after/);assert.deepEqual(args,[session,owner]);return {rows:[{active:true}]};
  }});
  assert.equal(await check({accountId:owner,sessionId:session}),true);
  assert.equal(await check({accountId:owner,sessionId:'invalid'}),false);
  assert.equal(calls,1);
  const wrong=createSessionChecker({query:async()=>({rows:[{active:'true'}]})});
  assert.equal(await wrong({accountId:owner,sessionId:session}),false);
});
function fixture({active=true, mfa=true, account=owner, limiter=true}={}) {
  const calls=[];
  const pool={connect:async()=>{throw Error('unexpected');},query:async(sql,args)=>{
    calls.push(sql);
    if(sql.includes('auth.sessions'))return {rows:[{active}]};
    if(sql.includes('command_rate_limits'))return {rows:limiter?[{hits:1}]:[]};
    if(sql.includes('subscriptions'))return {rows:[{paid:'0',past_due:'0',active_devices:'0',unprocessed_events:'0'}]};
    throw Error('unexpected query');
  }};
  const createClient=(origin,key,opts)=>{
    assert.equal(origin,url);assert.equal(opts.auth.persistSession,false);
    const now=Math.floor(Date.now()/1000);
    return {auth:{
      getClaims:async(t)=>({data:{claims:{iss:url+'/auth/v1',aud:'authenticated',sub:account,session_id:session,exp:now+60,aal:mfa?'aal2':'aal1',amr:[{method:'totp',timestamp:now}]}}}),
      getUser:async(t)=>({data:{user:{id:account,email:'test@example.invalid',email_confirmed_at:'2026-01-01'}}})
    }};
  };
  const config={pool,createClient,supabaseUrl:url,publishableKey:'sb_publishable_test',ownerAccountId:owner};
  return {config,calls};
}
const request=()=>new Request('https://command.example/v1/command/summary',{headers:{authorization:'Bearer '+token}});
test('runtime composes verified identity, active session, persistent limiter and database summary',async()=>{
  const {config,calls}=fixture();
  const r=await createCommandRuntime(config)(request());
  assert.equal(r.status,200);assert.deepEqual(await r.json(),{paidSubscriptions:0,pastDueSubscriptions:0,activeDevices:0,pendingPaymentEvents:0});
  assert.equal(calls.length,3);
});
test('revoked session, missing MFA, non-owner and exhausted limit never read metrics',async()=>{
  for(const [options,status] of [[{active:false},401],[{mfa:false},403],[{account:session},403],[{limiter:false},429]]){
    const {config,calls}=fixture(options);
    assert.equal((await createCommandRuntime(config)(request())).status,status);
    assert.ok(!calls.some(q=>q.includes('subscriptions')));
  }
});
test('runtime rejects secret key and unexpected identity host',()=>{
  const {config}=fixture();
  assert.throws(()=>createCommandRuntime({...config,publishableKey:'sb_secret_test'}));
  assert.throws(()=>createCommandRuntime({...config,supabaseUrl:'https://example.invalid'}));
});
