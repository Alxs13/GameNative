import test from 'node:test';
import assert from 'node:assert/strict';
import { createIdentityAdapter } from './command-ui/supabase-identity.mjs';

const factor={id:'verified-id',status:'verified',factor_type:'totp',friendly_name:'Phone'};
function setup(options={}) {
  let logout=0, challenges=0;
  const sdk={auth:{
    signOut:async()=>{logout++;return {error:null}},
    signInWithPassword:async input=>({data:{user:{email_confirmed_at:options.unverified?null:'2026-01-01'}}}),
    mfa:{
      listFactors:async()=>({data:{totp:options.noFactor?[]:[factor]}}),
      challengeAndVerify:async input=>{challenges++;assert.equal(input.factorId,factor.id);return {error:options.badCode?{}:null}},
      getAuthenticatorAssuranceLevel:async()=>({data:{currentLevel:options.lowLevel?'aal1':'aal2'}})
    },
    getSession:async()=>({data:{session:{access_token:'a.b.c',expires_at:Math.floor(Date.now()/1000)+600}}})
  }};
  const config={
    projectUrl:'https://exampleproject.supabase.co',publishableKey:'sb_publishable_test',
    createClient:(url,key,opts)=>{assert.equal(opts.auth.persistSession,false);assert.equal(opts.auth.autoRefreshToken,false);return sdk},
    requestCredentials:async()=>({email:'test@example.invalid',password:'example-only'}),
    requestTotp:async()=>({factorId:options.invalidFactor?'unknown':factor.id,code:'123456'}),
  };
  return {config,stats:()=>({logout,challenges})};
}
test('verified password and existing TOTP are both required before returning token',async()=>{
  const {config,stats}=setup();const provider=createIdentityAdapter(config);
  assert.equal(await provider.getAccessToken(),null);
  await provider.signInWithMfa();assert.equal(await provider.getAccessToken(),'a.b.c');
  await provider.signOut();assert.equal(await provider.getAccessToken(),null);assert.equal(stats().logout,1);
});
test('unverified email, absent factor, invalid factor, rejected code and AAL1 fail closed',async()=>{
  for(const options of [{unverified:true},{noFactor:true},{invalidFactor:true},{badCode:true},{lowLevel:true}]){
    const {config,stats}=setup(options);const provider=createIdentityAdapter(config);
    await assert.rejects(provider.signInWithMfa(),/unauthorized|mfa_enrollment_required/);
    assert.equal(await provider.getAccessToken(),null);
    assert.equal(stats().logout,1);
    if(options.unverified||options.noFactor||options.invalidFactor)assert.equal(stats().challenges,0);
  }
});
test('rejects secret API key and untrusted origin',()=>{
  const {config}=setup();
  assert.throws(()=>createIdentityAdapter({...config,publishableKey:'sb_secret_test'}));
  assert.throws(()=>createIdentityAdapter({...config,projectUrl:'https://example.invalid'}));
});
