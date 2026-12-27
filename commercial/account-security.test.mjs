import test from 'node:test';
import assert from 'node:assert/strict';
import {createAccountSecurity} from './account-ui/security.mjs';
const id='11111111-1111-4111-8111-111111111111',fid='22222222-2222-4222-8222-222222222222',cid='33333333-3333-4333-8333-333333333333';
const config={projectUrl:'https://example.supabase.co',publishableKey:'sb_publishable_test'};
function fixture({existing=false,confirmed=true}={}){
 let verified=existing, calls=[];
 const client=createAccountSecurity({...config,fetcher:async(url,opts)=>{
  assert.equal(opts.redirect,'error');assert.equal(opts.credentials,'omit');const p=url.slice(config.projectUrl.length+'/auth/v1'.length);calls.push(p);
  if(p==='/token?grant_type=password'){assert.equal(opts.headers.Authorization,undefined);return Response.json({access_token:'a.b.c',expires_in:3600});}
  assert.match(opts.headers.Authorization,/^Bearer /);
  if(p==='/user')return Response.json({id,email:'test@example.invalid',email_confirmed_at:confirmed?'2026-01-01':null,factors:verified?[{id:fid,status:'verified',factor_type:'totp'}]:[]});
  if(p==='/factors')return Response.json({id:fid,type:'totp',totp:{secret:'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567'}});
  if(p.endsWith('/challenge'))return Response.json({id:cid});
  if(p.endsWith('/verify')){assert.deepEqual(JSON.parse(opts.body),{challenge_id:cid,code:'123456'});verified=true;return Response.json({access_token:'d.e.f',expires_in:3600});}
  if(p==='/logout?scope=local')return new Response(null,{status:204});
  throw Error('unexpected');
 }});
 return {client,calls};
}
const credentials={email:'test@example.invalid',password:'example-password'};
test('confirmed user may enroll and verify without persisting or exporting tokens',async()=>{
 const {client,calls}=fixture();assert.deepEqual(await client.signIn(credentials),[]);const f=await client.enroll();assert.equal(f.id,fid);assert.ok(f.secret);
 await assert.rejects(client.verify({factorId:cid,code:'123456'}),/invalid_factor/);
 assert.equal(await client.verify({factorId:fid,code:'123456'}),true);await client.signOut();
 assert.equal(calls.at(-1),'/logout?scope=local');assert.equal('getAccessToken' in client,false);
});
test('existing factor is not replaced and unconfirmed accounts cannot enroll',async()=>{
 const a=fixture({existing:true});assert.equal((await a.client.signIn(credentials)).length,1);await assert.rejects(a.client.enroll(),/existing_factor/);
 const b=fixture({confirmed:false});await assert.rejects(b.client.signIn(credentials),/email_unverified/);await assert.rejects(b.client.enroll(),/enrollment_unavailable/);assert.equal(b.calls.at(-1),'/logout?scope=local');
});
