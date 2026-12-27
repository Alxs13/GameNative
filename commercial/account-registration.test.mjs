import test from 'node:test';
import assert from 'node:assert/strict';
import {createSignup} from './account-ui/signup.mjs';
import {withAccountRegistration} from './account-registration.mjs';
const config={projectUrl:'https://example.supabase.co',publishableKey:'sb_publishable_test'};
test('registration requests credentials only at the trusted provider with fixed callback and ignores returned session',async()=>{
 const signup=createSignup({...config,redirectTo:'https://bee.example/account/',fetcher:async(url,opts)=>{
  assert.equal(url,'https://example.supabase.co/auth/v1/signup?redirect_to=https%3A%2F%2Fbee.example%2Faccount%2F');assert.equal(opts.credentials,'omit');assert.equal(opts.redirect,'error');assert.equal(JSON.parse(opts.body).email,'user@example.invalid');
  return {ok:true,status:200,json:()=>{throw Error('must not read token payload')}};
 }});
 assert.equal(await signup({email:'user@example.invalid',password:'a-long-example-password'}),true);
 await assert.rejects(signup({email:'bad',password:'tiny'}),/invalid_registration/);
});
test('registration stays disabled without deliberate enablement, does not accept submitted credentials at Render',async()=>{
 const h=withAccountRegistration(async()=>new Response('old'),config);
 const req=(p,opts)=>h(new Request('https://bee.example'+p,opts));
 assert.deepEqual(await (await req('/account/config.json')).json(),{enabled:false});
 assert.equal((await req('/account/',{method:'POST',body:'password=bad'})).status,405);
 assert.equal((await req('/account/')).status,200);
 assert.equal((await req('/account/../schema-review.sql')).status,200); // forwarded to existing gateway, not served here
 assert.equal((await req('/account/unknown')).status,404);
});
test('enabled registration exposes only public configuration and restricts CSP',async()=>{
 const h=withAccountRegistration(()=>{}, {...config,enabled:true});
 const r=await h(new Request('https://bee.example/account/config.json'));
 assert.deepEqual(await r.json(),{enabled:true,...config});
 assert.match(r.headers.get('content-security-policy'),/connect-src 'self' https:\/\/example\.supabase\.co/);
});
